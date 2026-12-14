# 知识库内容复核清单（全量 12 篇）

> 状态：结构校验已通过（`/api/knowledge/validate` 返回 `[]`）。以下为内容正确性的人工/实测复核清单，逐条打勾后升级为“已确认”。

## 一、复核维度
- [ ] 版本范围与依赖是否与实际一致（对照 1.2.24/47/68/80/83 实测）
- [ ] 调用链节点是否完整（入口→解析/校验→gadget→sink）
- [ ] 每步类名/方法名是否正确
- [ ] payload 是否可复现（占位符已说明）
- [ ] 业务字段绑定是否合理（prefs / orderParams）
- [ ] 参考来源是否记录

## 二、逐篇清单
| 文章 | 链节点 | 结构校验 | 实测复核 | 备注 |
|---|---|---|---|---|
| Fastjson AutoType 基础与反序列化原理 | — | ✅ | 待 | 概念篇 |
| JNDI + Class 缓存绕过 | 5 | ✅ | 待 | 1.2.47 可用 |
| TemplatesImpl 字节码执行 | 5 | ✅ | 待 | 需 SupportNonPublicField |
| BCEL + Class 缓存绕过 | 4 | ✅ | 待 | 需 tomcat-dbcp |
| MyBatis + BCEL | 4 | ✅ | 待 | 需 mybatis |
| C3P0 二次反序列化 | 4 | ✅ | 待 | 需 c3p0 + CC |
| Commons-IO 读写文件链 | 4 | ✅ | 待 | 需 commons-io |
| MySQL JDBC 反序列化 RCE | 4 | ✅ | 待 | 需 mysql 5.1.x + fake server |
| Groovy 类加载 RCE | 4 | ✅ | 待 | 需 groovy |
| AspectJ 报错回显读文件 | 4 | ✅ | 待 | 需 aspectjtools |
| Fastjson 检测与防御总览 | — | ✅ | — | 防御篇 |
| Fastjson 版本与利用链矩阵 | — | ✅ | 待 | 随实测更新 |

## 三、自动化验证结果
- `tools/payload-check.mjs`：9 篇含 Payload 的文章全部 JSON 语法有效（9/9，0 失败）。
- `tools/smoke-test.mjs`：全站 47/47 通过（知识库 12 篇、9 条链、搜索、源码、业务页面/接口、专家接口、聚焦参数）。
- `GET /api/knowledge/validate`：0 问题。

## 四、已知待办
1. 对每条链在对应版本镜像上跑“最小 payload + 无害 marker”，记录证据（截图/日志）。
2. 补充官方 CVE/公告链接到各文章「参考」。
3. 校正 payload 中的占位符说明（`<BASE64_BYTECODE>`、`$$BCEL$$...`、fake MySQL 地址等）。
4. 依据 `tools/extract-source.mjs` 抽取的真实类方法签名，核对每个节点的 `className/method`。
