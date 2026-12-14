# 1.0.0 知识条目 → v2 交付覆盖矩阵

- 原项目导航条目：28
- 复用已有文章：11
- 新增文章：17
- 覆盖率：**100%**（28/28）

| # | 原分组 | 原标签 | 原场景 id | v2 文章 id | 状态 |
|---|---|---|---|---|---|
| 1 | 鉴别 FastJSON | 报错探FastJson | detect-err | detect-err | 新增 |
| 2 | FastJSON 版本检测 | AutoCloseable 探版本 | detect-autoCloseable | detect-autoCloseable | 新增 |
| 3 | FastJSON 版本检测 | Dnslog 探版本 | detect-dnslog | detect-dnslog | 新增 |
| 4 | 依赖探测 (Classpath 枚举) | 依赖探测 | dep-detect | dep-detect | 新增 |
| 5 | FastJSON <=1.2.24 经典漏洞 | JNDI注入 | v124-jndi | jndi-class-bypass | 复用已有文章 |
| 6 | FastJSON <=1.2.24 经典漏洞 | BCEL RCE | v124-bcel | bcel-class-bypass | 复用已有文章 |
| 7 | FastJSON <=1.2.24 经典漏洞 | TemplatesImpl RCE | v124-templates | templatesimpl-rce | 复用已有文章 |
| 8 | FastJSON <=1.2.47 缓存绕过 | JNDI+Class绕过 | v147-jndi | jndi-class-bypass | 复用已有文章 |
| 9 | FastJSON <=1.2.47 缓存绕过 | BCEL+Class绕过 | v147-bcel | bcel-class-bypass | 复用已有文章 |
| 10 | FastJSON <=1.2.47 缓存绕过 | Mybatis+BCEL | v147-mybatis | mybatis-bcel | 复用已有文章 |
| 11 | FastJSON <=1.2.47 缓存绕过 | C3P0二次反序列化 | v147-c3p0 | c3p0-hex | 复用已有文章 |
| 12 | FastJSON 1.2.60~1.2.67 特定链 | 1.2.60 JNDIConfiguration | v160-commons-config-jndi | v160-commons-config-jndi | 新增（含链） |
| 13 | FastJSON 1.2.60~1.2.67 特定链 | 1.2.61 JNDIConfiguration2 | v161-commons-config2-jndi | v161-commons-config2-jndi | 新增（含链） |
| 14 | FastJSON 1.2.60~1.2.67 特定链 | 1.2.67 Shiro JNDI | v167-shiro-jndi | v167-shiro-jndi | 新增（含链） |
| 15 | FastJSON 1.2.60~1.2.67 特定链 | 1.2.36~1.2.62 DoS | v136-regex-dos | v136-regex-dos | 新增 |
| 16 | FastJSON <=1.2.68 文件读写 | 读文件(报错) | v168-readfile | commons-io-rw | 复用已有文章 |
| 17 | FastJSON <=1.2.68 文件读写 | 读文件(DNSLOG) | v168-readfile-dns | v168-readfile-dns | 新增 |
| 18 | FastJSON <=1.2.68 文件读写 | JDK11写文件 | v168-write-jdk11 | v168-write-jdk11 | 新增（含链） |
| 19 | FastJSON <=1.2.68 文件读写 | JDK8写JSP | v168-write-jdk8 | v168-write-jdk8 | 新增（含链） |
| 20 | FastJSON <=1.2.68 文件读写 | 创建目录 | v168-lockable-dir | v168-lockable-dir | 新增（含链） |
| 21 | FastJSON <=1.2.68 文件读写 | JSP条件说明 | v168-write-jsp | v168-write-jsp | 新增 |
| 22 | FastJSON <=1.2.68 文件读写 | MySQL JDBC RCE | v168-mysql | mysql-jdbc | 复用已有文章 |
| 23 | FastJSON <=1.2.83 高版本利用 | Groovy RCE | v180-groovy | groovy-rce | 复用已有文章 |
| 24 | FastJSON <=1.2.83 高版本利用 | 1.2.83 JSONType 类加载 | v183-jsontype | v183-jsontype | 新增（含链） |
| 25 | FastJSON <=1.2.83 高版本利用 | Aspectj 读文件 | v180-aspectj | aspectj-readfile | 复用已有文章 |
| 26 | WAF 绕过技巧 | Unicode/Hex 编码 | waf-unicode | waf-unicode | 新增 |
| 27 | WAF 绕过技巧 | _和-绕过 | waf-underscore | waf-underscore | 新增 |
| 28 | WAF 绕过技巧 | 字符填充 | waf-padding | waf-padding | 新增 |
