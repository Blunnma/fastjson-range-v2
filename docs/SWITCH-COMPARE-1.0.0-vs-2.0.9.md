# 切换逻辑对比：1.0.0 vs 2.0.9（实测）

> 测试时间：2026-11-27 10:47–10:56
> 旧版：`fastjson-rangefield` 1.0.0，`http://127.0.0.1:7070/`
> 新版：`fastjson-range-v2` 2.0.9，`http://127.0.0.1:7080/range`

## 一、前置操作

| 项 | 结果 |
|---|---|
| 7070 原占用进程 | IntelliJ `mvn spring-boot:run` 的 java 进程（PID 14304），已终止 |
| 1.0.0 启动方式 | `java -jar target/fastjson-rangefield-1.0.0.jar`，`SERVER_PORT=7070` |
| 启动确认 | `/api/info` 返回 `fastjsonVersion=1.2.47`、`pid=61224`；页面标题「FastJSON 全版本漏洞测试靶场」 |
| 新版状态 | 2.0.9 运行于 7080，`/api/range/version` 正常 |

## 二、1.0.0 的切换实现（源码）

**后端** `RuntimeController.performSwitch()`：

```
改 pom.xml（fastjson.version / commons.io.version / mysql.version）
→ 生成 restart.ps1 / restart.sh
→ 脚本：sleep 2 → 轮询端口并 kill 旧进程 → sleep 0.8
        → mvn compile spring-boot:run -DskipTests
→ 当前进程 Thread.sleep(800) 后 System.exit(0)
```

**前端** `login.html`：

```js
switchRuntime() → POST /api/runtime/switch
waitForRuntime(target):
  poll() → loadInfo() → infoMatchesRuntime(d,target)?
    是 → loadRuntimeList() + 状态文字 + toast   // 没有 location.reload()
    否 → setTimeout(poll, 2000)
  catch → setTimeout(poll, 2000)                 // 服务中断期间静默重试
```

**关键点：1.0.0 的页面从不刷新**。服务确实会中断，但浏览器停留在原页面，用户只看到状态文字从 `restarting...` 变回 `pid xxx`。

## 三、2.0.9 的切换实现

与 1.0.0 同架构（改 pom + 重启进程），差异：

| 项 | 1.0.0 | 2.0.9 |
|---|---|---|
| 完成判定 | `fastjsonVersion`（pom 声明值）等四字段 | `fastjsonLibraryVersion`（实际加载）+ **PID 变化** |
| 页面刷新 | 无 | **无**（已移除 `location.reload()`） |
| 轮询间隔 | 2000ms / 首轮 2500ms | 300ms |
| 用户反馈 | 右上角状态文字 | 全屏遮罩「正在切换环境 + 秒数」 |
| 失败保护 | 无 | 预检（无 jar 且无 Maven 直接拒绝）+ 看门狗 30s 回滚 |
| Maven 参数 | 无 `-o` | `-o` 离线，失败快速退出 |

## 四、双向切换实测

探测方式：切换期间每 200ms 请求一次 `/api/info`（旧版）或 `/api/range/version`（新版），记录失败次数。

| 轮次 | 版本 | 方向 | 总耗时 | 失败探测 | 断服窗口 |
|---|---|---|---|---|---|
| 1 | 1.0.0 | 1.2.47 → 1.2.68 | **8.24 s** | 6 次 | **≈6.1 s** |
| 2 | 1.0.0 | 1.2.68 → 1.2.47 | **8.47 s** | 6 次 | **≈6.0 s** |
| 3 | 2.0.9 | 1.2.83 → 1.2.47 | **9.87 s** | 7 次 | **≈7.3 s** |
| 4 | 2.0.9 | 1.2.47 → 1.2.83 | **9.45 s** | 7 次 | **≈7.0 s** |

- 两次切换后 PID 均变化、版本均正确；
- 新旧两版断服窗口同一量级（6–7 s），这是「重启进程」架构的固有成本；
- 2.0.9 略慢约 1–1.5 s，原因是增加了 `-o` 与更完整的 Maven 生命周期，但换来了失败回滚能力。

## 五、页面表现对比

| 场景 | 1.0.0 | 2.0.9 |
|---|---|---|
| 切换中 | 页面保持，状态文字 `restarting...` | 页面保持，全屏遮罩 + 秒数 |
| 切换完成 | 原地更新下拉/状态 | 原地更新下拉/状态/文章适用性 |
| 是否出现浏览器「拒绝连接」 | 否（不刷新） | **否（不刷新）** |
| 手动刷新切换中的页面 | 会短暂拒绝连接（两版相同） | 同左 |

## 六、结论

1. 7070 已释放并成功运行 1.0.0 官方 jar；
2. 双向切换（正向 + 回切）在新旧两版均验证通过，版本与 PID 均正确变化；
3. 两版切换都是「进程重启」模型，断服约 6–7 秒，**差异在于页面是否刷新**：1.0.0 从不刷新，2.0.9 已对齐；
4. 2.0.9 额外具备：遮罩提示、完成判定更严格、失败自动回滚。

> 若要彻底消除 6–7 秒断服，需要蓝绿双实例 + 反向代理（见 `RUNTIME-SWITCH-OPTIMIZATION.md` 方案 B）。
