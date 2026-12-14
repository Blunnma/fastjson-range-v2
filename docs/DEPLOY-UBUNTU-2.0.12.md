# Ubuntu 部署测试报告 — FastJSON 靶场 v2 2.0.12

- 测试时间：2026-11-27 11:33–11:42
- 目标主机：`<LAB_HOST_1>`（Ubuntu）
- 账号：`<USER>`
- 版本：**2.0.12**（fastjson 1.2.47 / commons-io 2.6 / mysql-connector 5.1.47）

## 一、部署节点

| 节点 | 方式 | 端口 | 说明 |
|---|---|---|---|
| JAR 节点 | `java -jar fastjson-rangefield-2.0.12.jar` | 7080 | `/home/<USER>/fastjson/app2/fastjson-range-2.0.2` |
| Docker 节点 | `fastjson-range-v2:2.0.12` 容器 | 7081→8080 | 数据卷 `fastjson_range_data:/data` |

## 二、启动与基础检查

| 检查项 | JAR 7080 | Docker 7081 |
|---|---|---|
| `/api/range/health` | 200 `{"ok":true}` | 200 `{"ok":true}` |
| `/api/range/version` | `fastjsonVersion=1.2.47`、`fastjsonLibraryVersion=1.2.47` | 同左 |
| 进程 | PID 388262 | 容器内 PID 1 |
| JDK | 1.8.0_452 | 1.8.0_512 |
| 知识库 `/api/knowledge/list` | 29 篇 | 29 篇 |
| 商城 `/app/shop` | 200 | 200 |
| 登录 `/app/login` | 200 | 200 |
| 个人中心 `/app/profile` | 200 | 200 |

## 三、发包测试

请求：

```http
POST /api/poc/run
Content-Type: application/json

{"scenarioId":"expert","endpoint":"/api/parse","payload":"{\"@type\":\"java.lang.AutoCloseable\"","expected":"auto"}
```

结果：

| 节点 | HTTP | verifyStatus | parseStatus |
|---|---|---|---|
| JAR 7080 | 200 | **success** | 200 |
| Docker 7081 | 200 | **success** | 200 |

补充验证：

| 接口 | JAR 7080 | Docker 7081 |
|---|---|---|
| `POST /api/parse` `{"@type":"java.lang.AutoCloseable"}` | 200，`success:true`，`parsedType:com.sun.proxy.$Proxy79` | 同左 |
| `POST /api/tools/check-class` `com.sun.org.apache.bcel.internal.util.ClassLoader` | 200，`exists:true` | 200，`exists:true` |
| `POST /api/tools/check-class` `java.lang.Runtime` | 200，`exists:true` | 200，`exists:true` |

## 四、冒烟测试

```bash
BASE_URL=http://<LAB_HOST_1>:7080 node tools/smoke-test.mjs  → SUMMARY 78/78
BASE_URL=http://<LAB_HOST_1>:7081 node tools/smoke-test.mjs  → SUMMARY 78/78
```

## 五、修复记录

- 首次部署的 2.0.12 jar 因本地 pom 在上一次切换测试后停留在 1.2.68，导致 Ubuntu 节点出现
  `rangeVersion=1.2.47` 但 `fastjsonLibraryVersion=1.2.68` 的不一致；
- 已用 `fastjson.version=1.2.47` 重新 `clean package`，校验 `BOOT-INF/lib/fastjson-1.2.47.jar` 后重新部署，
  两个节点均恢复 `declared == library == 1.2.47`。

## 六、结论

- JAR 节点（7080）与 Docker 节点（7081）均启动正常、页面可访问；
- 知识库 29 篇全部可读；
- 发包链路（`/api/poc/run` → `/api/parse`）验证成功；
- 冒烟 78/78 全部通过。
