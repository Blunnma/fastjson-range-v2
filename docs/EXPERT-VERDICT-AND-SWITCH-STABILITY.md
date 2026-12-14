# 专家模式判定与热切换稳定性 · 验证记录

> 运行实例：http://127.0.0.1:7080/range　Fastjson 1.2.47（可热切换）

## 一、热切换稳定性（连续 5 次切换，含跨版本回切）

| 步骤 | 目标 | 结果 | 7080 监听数 | mvn spring-boot:run 进程 |
|---|---|---|---|---|
| 1 | 1.2.24 | ✅ 成功（current=1.2.24, lib=1.2.24） | 1 | 1 |
| 2 | 1.2.68 | ✅ 成功 | 1 | 1 |
| 3 | 1.2.47 | ✅ 成功 | 1 | 1 |
| 4 | 1.2.24（回归 payload） | ✅ 成功 | 1 | 1 |
| 5 | 1.2.47（回归 payload） | ✅ 成功 | 1 | 1 |

稳定性改造点：
1. 重启脚本先**等待并强制释放端口**（最多 20 次轮询），避免 `Address already in use`；
2. 每次切换前**清理历史遗留的 `mvn spring-boot:run` / cmd 进程**（多次切换不再累积，实测始终只有 1 个）；
3. 重启脚本改为 `Start-Process -WindowStyle Hidden`（Windows）/ `nohup`（Linux）**独立后台运行**，父进程退出不影响新进程；
4. 脚本内显式导出 `FASTJSON_RUNTIME_ENABLED/PROJECT_DIR/MAVEN/MAVEN_REPO`，切换后的新进程仍可继续切换；
5. 启动命令不再强制 `-o`（离线），避免新版本 jar 未在本地仓库时启动失败；
6. 新增 `GET /api/runtime/switch-status`：`switching`、`lastTargetVersion`、`currentFastjsonVersion`、`libraryFastjsonVersion`、`pid`、`elapsedMs`、`logTail`（切换日志尾部），前端切换超时可直接查日志；
7. 前端切换改为**带秒级进度**的轮询（最多 120s），成功后自动刷新，超时提供「查看日志」。

## 二、专家模式：直接复制 payload 即可判定

### 判定器（RunVerdict）
把「HTTP 状态 + 回显 + 产物 + 证据」归一成 4 态结论，**不依赖额外参数**（expected 可省略，自动推断）：

| 状态 | 含义 | 前端徽章 |
|---|---|---|
| success | 命中期望（解析成功 / 产物落地 / 链特征 / 报错回显） | ✅ 判定成功 |
| chain | 链已触发，但外部依赖（LDAP/FakeMySQL/远程类）缺失 | 🔗 链已触发 |
| blocked | 被 autoType 拦截（版本/配置不符） | ⛔ 被 autoType 拦截 |
| failed | 未触发 | ⚠ 未触发 |

自动推断规则：有产物 → `artifact`；命中链特征 → `chain`；`/api/raw`、`/api/jsontype` 有异常回显 → `any-error`；其余 → `parse-ok`。

### 实测（文章里原样复制 payload）
| 场景 | 端点 | 版本 | 结论 |
|---|---|---|---|
| 简单 JSON `{"a":1}` | /api/parse | 1.2.47 | ✅ 解析成功 |
| JNDI + Class 绕过 | /api/parse | 1.2.47 | ✅ 链已触发（set property error, autoCommit） |
| C3P0 二次反序列化 | /api/parse | 1.2.47 | ✅ 链已触发（userOverridesAsString） |
| 报错探测（不闭合） | /api/raw | 1.2.47 | ✅ 出现异常回显（syntax error） |
| TemplatesImpl | /api/templates | 1.2.47 | ⛔ 被 autoType 拦截（提示切版本） |
| TemplatesImpl | /api/templates | 1.2.24 | ✅ 解析成功（parsedType=TemplatesImpl） |
| JNDI | /api/parse | 1.2.24 | ✅ 链已触发 |
| BCEL | /api/bcel | 1.2.24 | ✅ 链已触发（Cannot load JDBC driver class） |

## 三、顺带修复的真实缺陷
1. **`/api/templates` 根节点 ClassCastException**
   - 原因：`JSON.parseObject(text, Feature.SupportNonPublicField)` 返回类型固定为 `JSONObject`，根节点是 `@type` 对象时必然抛 `ClassCastException`（1.2.24 实测）。
   - 修复：改用 `JSON.parse(text, Feature.SupportNonPublicField)` 按 `Object` 接收，并加入 TemplatesImpl 白名单。
2. **4xx/5xx 响应体丢失**
   - 原因：`RestTemplate` 抛 `HttpStatusCodeException` 时只捕获到 message，判定拿不到真实回显。
   - 修复：单独捕获 `HttpStatusCodeException`，保留 `responseBody` 与状态码。
3. **`RunRecord` 增加 `parseStatus` / `verdict` / `expected`**，前端可展示完整判定链（http / api-success / artifacts / evidence / chain-marker / blocked / error-echo）。

## 四、回归
- 全站冒烟：**78/78 通过**。
- 切换后连续 payload 验证：跨版本（1.2.24 ↔ 1.2.47）判定均正确。
