---
id: detection-defense
title: Fastjson 检测与防御总览
category: 防御
navLabel: 检测与防御总览
navOrder: -2
learnOrder: -2
difficulty: 入门
affected: "all"
dependencies: 
scenario: 
businessEndpoint: 
businessField: 
summary: 汇总 Fastjson 漏洞的检测特征、修复建议与版本升级策略。
versions: all
---

# Fastjson 检测与防御总览

## 检测特征
- 请求体出现 @type 字段及可疑类名（TemplatesImpl、JdbcRowSetImpl、BasicDataSource、WrapperConnectionPoolDataSource 等）
- 出现 $$BCEL$$、HexAsciiSerializedMap、_bytecodes、statementInterceptors、autoDeserialize 等关键字
- DNS/JNDI/LDAP/RMI 外连异常

## 修复建议
- 升级到安全版本，开启 safeMode
- 配置 autoType 白名单，禁止不必要依赖
- 对 JSON 输入做严格校验
- 限制服务器出网与 JDBC 参数可控

## 业务影响
- 反序列化 RCE 通常直接导致服务器失陷，需结合 WAF、RASP、日志审计多层防护。
