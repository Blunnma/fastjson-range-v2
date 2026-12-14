# 运行时切换耗时优化方案（深度分析）

> 版本：2.0.4
> 测试环境：Windows 10 / JDK 8u191 / 16 GB RAM；Ubuntu 20.04 / JDK 8u452 / 3.9 GB RAM
> 结论先行：**当前已从约 13–16 秒降到 6.6 秒（实测）**；若要做到「点击即切」，需要蓝绿双实例（<300ms）或类加载器隔离（<50ms）。

---

## 一、现状拆解：一次切换到底在等什么

`POST /api/runtime/switch` 的实际链路：

```
前端点击
  └─ 写 pom.xml（fastjson.version / commons.io.version / mysql.version）
  └─ 生成 restart.ps1 / restart.sh
  └─ 启动脚本
       ├─ sleep（旧版固定 2s）
       ├─ 轮询端口并 kill 旧进程（最多 20×0.5s）
       ├─ pkill 遗留 mvn spring-boot:run
       ├─ sleep 0.8s
       └─ mvn compile spring-boot:run -DskipTests   ← 最重的一步
  └─ 当前 JVM Thread.sleep(800) 后 System.exit(0)
前端每 2s 轮询 /api/runtime/switch-status，直到端口恢复（首轮还要等 2.5s）
```

时间构成（实测/估算）：

| 阶段 | 耗时 | 说明 |
|---|---|---|
| 固定 sleep（旧版） | 2.0 s | 完全可去掉 |
| 杀进程 + 端口释放 | 0.5–3 s | 取决于是否有残留 mvn 进程 |
| Maven 引导 + 编译 | 1.5–3 s | `mvn compile spring-boot:run` 的插件启动开销 |
| **Spring Boot 冷启动** | **4.3–5.0 s** | 实测 4.95 s 到 `/health` 可用 |
| 前端轮询延迟 | 0–4.5 s | 2 s 间隔 + 2.5 s 首轮 |
| **合计（旧版体感）** | **13–16 s** | |

---

## 二、实测基线（本机 JDK8）

| 场景 | 实测耗时 | 说明 |
|---|---|---|
| 纯 JVM 冷启动到 `/api/range/health` 可用 | **4.95 s** | 任何「重启进程」方案的理论下限 |
| 旧链路（pom + `mvn compile spring-boot:run`） | ~11.3 s（服务端） | 含 sleep 2s / 0.8s |
| **优化后 Maven 路径**（去固定 sleep + 300ms 轮询） | **9.13 s** | 实测 2.0.4 |
| **优化后矩阵 jar 路径**（`java -jar runtimes/fastjson-x.jar`） | **6.59 s** | 实测 2.0.4，省掉 Maven |
| 前端感知额外延迟 | 旧 +0–4.5 s → 新 +0–0.3 s | |

> 结论：**只要还重启 JVM，5 秒是硬下限**。想把切换做到「秒内」，必须避免冷启动。

---

## 三、五个优化方向

### 方案 A：预构建版本矩阵（已落地，-2.5s）

**做法**：构建期把每个 fastjson 版本各打一个 fat jar：

```
runtimes/
  fastjson-1.2.24.jar
  fastjson-1.2.47.jar
  fastjson-1.2.68.jar
  fastjson-1.2.80.jar
  fastjson-1.2.83.jar
```

切换时 `RuntimeController.findLaunchJar()` 命中则直接：

```bash
java -XX:TieredStopAtLevel=1 -Xverify:none -jar runtimes/fastjson-1.2.68.jar
```

未命中回退 Maven（保证正确性，不会出现「jar 里是旧版本」的错配）。

**收益**：省掉 Maven 引导 + 编译 ≈ 2.5 s。
**成本**：5 × 50 MB ≈ 250 MB 磁盘（可用瘦 jar + 共享 lib 压到 ~80 MB）。
**脚本**：`scripts/build-runtime-matrix.ps1` / `.sh`（`--offline` 可离线构建）。
**注意**：`1.2.80` 需本地仓库有对应依赖，否则该版本会回退 Maven。

---

### 方案 B：蓝绿双实例 + 反向代理切换（推荐，<300ms）

**核心思路**：切换的不是「进程」，而是「流量指向」。

```
                 ┌──────────────┐
  用户 :7080 ──► │ Nginx (7080) │
                 └──────┬───────┘
                        │ upstream: blue | green
          ┌─────────────┴─────────────┐
          ▼                           ▼
   blue  JVM :8081              green JVM :8082
   fastjson 1.2.47              fastjson 1.2.68（预热中）
```

**切换流程**（目标版本先在空闲槽位启动，不打断当前服务）：

1. 读取当前 active = blue，备用 = green；
2. 用目标版本启动 green（`java -jar runtimes/fastjson-<target>.jar --server.port=8082`）；
3. 轮询 `http://127.0.0.1:8082/api/range/health` 直到 `ok=true`（约 5 s，但**后台进行**）；
4. `nginx -s reload` 把 upstream 从 blue 切到 green（**50–200 ms**）；
5. 等 5 s 让存量连接自然结束，停掉 blue；
6. 标记 active = green。

**收益**：用户点击到生效 **<300 ms**；切换期间页面不 404、不连接拒绝。
**成本**：常驻 2 个 JVM（2 × ~250 MB）；需要 Nginx（Ubuntu `apt install nginx` 即可）。
**风险**：内存翻倍；需要处理「切换时正在执行的请求」（等 5 s 优雅停机）。
**降级**：不装 Nginx 时可用 Spring 内置的 `Servlet` 反向代理（200 行左右），或直接让前端切端口（体验略差）。

Nginx 关键配置：

```nginx
upstream fastjson_active {
    server 127.0.0.1:8081 max_fails=1 fail_timeout=2s;   # blue
    # server 127.0.0.1:8082;                            # green（切换时替换）
    keepalive 32;
}
server {
    listen 7080;
    location / {
        proxy_pass http://fastjson_active;
        proxy_http_version 1.1;
        proxy_set_header Connection "";
        proxy_read_timeout 120s;
    }
}
```

---

### 方案 C：类加载器隔离（免重启，<50ms）

**核心思路**：fastjson 不从 fat jar 加载，而是运行期用独立 `URLClassLoader` 加载指定版本 jar。

```java
public final class FastjsonRuntime {
    private volatile URLClassLoader loader;
    private volatile Class<?> jsonClass;

    public synchronized void use(String version) throws Exception {
        URL jar = Paths.get("lib/fastjson-" + version + ".jar").toUri().toURL();
        URLClassLoader next = new URLClassLoader(new URL[]{jar}, ClassLoader.getPlatformClassLoader());
        Class<?> nextJson = Class.forName("com.alibaba.fastjson.JSON", true, next);
        Class<?> old = this.jsonClass;
        this.loader = next;
        this.jsonClass = nextJson;
        this.configClass = Class.forName("com.alibaba.fastjson.parser.ParserConfig", true, next);
        // 旧 loader 延迟关闭，等在途请求结束
    }

    public Object parse(String text) throws Exception {
        return jsonClass.getMethod("parse", String.class).invoke(null, text);
    }
}
```

**收益**：fastjson 版本切换 **5–50 ms**，无进程重启、无端口中断、无内存翻倍。
**成本/难点**：
- Controller 里所有 `com.alibaba.fastjson.JSON` 直接调用要改为门面（约 20 处）；
- `ParserConfig.getGlobalInstance()` 在每个 classloader 内独立，天然隔离；
- gadget 类（TemplatesImpl/JdbcRowSetImpl）需验证在 parent 可见性下仍可触发；
- **JDK 版本无法热切**（JVM 固定），JDK 维度仍需进程重启或蓝绿。
**适用**：只切 fastjson 版本的场景（占比最高）。
**建议**：作为 v3 架构演进，不建议在 2.x 上大改。

---

### 方案 D：工程化微优化（已落地）

| 项 | 改动 | 收益 |
|---|---|---|
| 去掉脚本固定 `sleep 2` | → `sleep 0.3` + 100 ms 端口轮询 | -1.7 s |
| 前端轮询 | `2000 ms` → `300 ms`，首轮 `2500 ms` → `300 ms` | 体感 -2～4 s |
| JVM 启动参数 | `-XX:TieredStopAtLevel=1 -Xverify:none` | -0.5～1 s |
| pom 备份 | 只保留最近 3 份（原来每次切换新增一个） | 防止目录膨胀 |
| 启动方式 | 优先预构建 jar，未命中回退 Maven | -2.5 s |

**还可以做**（未实施，需回归）：
- **AppCDS**：`-XX:SharedArchiveFile=app.jsa`，再省 0.5–1 s；
- **Spring lazy-init**：`spring.main.lazy-initialization=true`，省 1–2 s，但需回归 JSP 与定时任务；
- **精简自动配置**：排除未使用的 starter（如 thymeleaf 仅在页面用），启动可再快 0.5 s。

---

### 方案 E：JDK 维度的现实约束

JVM 一旦启动无法更换 JDK。JDK 切换只能：
1. 进程重启（5 s 下限）；
2. 蓝绿：每个 JDK 各预热一个实例，切换走代理（<300 ms）；
3. 容器化：每个 (JDK × fastjson) 组合一个镜像，K8s Service 切流量。

因此**「JDK + fastjson + CIO + MySQL」四维全组合不可能零成本热切**，实际应按使用频率分层：
- 高频：fastjson 版本（5 个）→ 类加载器或蓝绿；
- 低频：JDK / CIO / MySQL → 进程重启可接受。

---

## 四、方案对比

| 方案 | 切换耗时 | 内存成本 | 实现复杂度 | 风险 | 建议 |
|---|---|---|---|---|---|
| 现状（2.0.3 前） | 13–16 s | 1× | — | — | — |
| **A 矩阵 jar（2.0.4 已落地）** | **6.6 s** | 1× + 250 MB 磁盘 | 低 | 低 | ✅ 立即 |
| **B 蓝绿 + 代理** | **<300 ms** | 2× | 中 | 中（需 Nginx） | ✅ 下一步 |
| **C 类加载器** | **<50 ms** | 1× | 高 | 高（gadget 兼容） | 观望 / v3 |
| D 微优化（已落地） | -3～5 s | 0 | 低 | 低 | ✅ 立即 |

---

## 五、落地路线

### P0（已完成，2.0.4）
- 去固定 sleep、前端 300ms 轮询、JVM 轻量参数、pom 备份裁剪；
- `runtimes/` 矩阵 + `scripts/build-runtime-matrix.*`；
- 实测：**9.13 s（Maven 路径）→ 6.59 s（矩阵路径）**。

### P1（建议 1–2 天）
- 引入 Nginx 蓝绿：两个 JVM 槽位 + `nginx -s reload`；
- `RuntimeController` 增加 `/api/runtime/preheat`（预热目标版本到备用端口）与 `/api/runtime/activate`（切流量）；
- 目标：**点击到生效 <300 ms**；切换期间零 5xx。

### P2（可选，1 周）
- 抽 `FastjsonRuntime` 门面，classloader 隔离；
- 先只对 `/api/parse` 等 6 个解析端点生效，其余保持原样；
- 目标：fastjson 维度 **<50 ms**。

---

## 六、验收标准

| 指标 | 目标 |
|---|---|
| 切换接口返回 `success` 到新版本可服务 | P0 ≤ 7 s；P1 ≤ 0.3 s；P2 ≤ 0.05 s |
| 切换期间错误率 | P0 允许 1–2 次连接失败；P1/P2 要求 0 |
| 内存峰值 | P1 ≤ 2 × 单实例 |
| 版本错配 | 0（jar 内 fastjson 版本必须与目标一致，已由矩阵命名保证） |

---

## 七、本次实测记录

| 时间点 | 动作 | 结果 |
|---|---|---|
| 09:15 | 旧链路（未优化） | 约 11.3 s 服务端 + 前端 2–4.5 s |
| 09:16 | 优化后 Maven 路径 | **9.13 s** |
| 09:17 | 矩阵 jar 路径（1.2.68 → 1.2.24） | **6.59 s**，pid 变更，`fastjsonLibraryVersion=1.2.24` 校验通过 |
