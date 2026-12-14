# 安全声明（SECURITY）

**本项目是一个故意脆弱的漏洞复现靶场，不是生产软件。**

- 依赖中固定了多个历史高危版本（如 fastjson 1.2.24/1.2.47 等），这是复现漏洞的**刻意设计**，不是缺陷。
- 包含反序列化、JNDI 注入、BCEL、TemplatesImpl、文件读取/写入、命令执行、进程启动、JSP 编译执行等能力。
- 因此：

1. **只允许在本机（`127.0.0.1`）隔离环境运行。** `application.yml` 已固定 `server.address: 127.0.0.1`。
2. **禁止部署到公网、生产环境或可被他人访问的网段。**
3. **禁止在该机器上存放真实业务数据/凭据。** 运行产生的 `poc-temp/`、`logs/` 已加入 `.gitignore`。
4. 运行时版本切换已去除口令，仅由 `runtime.enabled` 控制；因靶场只监听 `127.0.0.1`，切勿改为对外监听。
5. 如确需局域网演示，必须自行增加访问控制与网络隔离，并承担全部风险。

## 已知“脆弱属预期”的依赖

| 依赖 | 版本 | 用途 |
|---|---|---|
| com.alibaba:fastjson | 1.2.24 / 1.2.47 / 1.2.68 / 1.2.80 / 1.2.83 | 复现目标（可切换） |
| commons-io | 2.6 / 2.8.0 | 文件读写链 |
| mysql-connector-java | 5.1.x / 6.x / 8.x | JDBC 反序列化链 |
| c3p0 / commons-collections / groovy / aspectj / shiro / commons-configuration | 见 pom.xml | 各类 gadget 链 |

请勿将本项目的 `pom.xml` 依赖直接用于任何真实项目。
