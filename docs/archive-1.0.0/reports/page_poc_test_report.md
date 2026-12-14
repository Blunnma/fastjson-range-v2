# 页面 POC 可用性测试报告

- 测试时间: 2026-07-13 11:23:46
- 目标地址: `http://localhost:7070`
- Burp 代理: `开启 (http://127.0.0.1:8080)`
- FastJSON: `1.2.68`
- JDK: `1.8.0_191`
- 测试结果: `32/32 可用`

| POC | 接口 | 结果 | HTTP | 详情 |
|:---|:---|:---|:---|:---|
| `detect-autoCloseable` | `/api/raw` | 通过 | HTTP 200 | 未开启 autoType，未添加白名单 - 默认安全配置 |
| `detect-dnslog` | `/api/parse` | 通过 | HTTP 200 | java.net.Inet4Address |
| `detect-err` | `/api/login` | 通过 | HTTP 200 | 登录成功 username=null |
| `detect-dnslog-verify` | `/api/parse` | 通过 | HTTP 200 | java.net.Inet4Address |
| `dep-detect` | `/api/parse` | 通过 | HTTP 200 | 失败: JSONException: autoType is not support. java.lang.Class |
| `dep-list` | `/api/tools/check-class` | 通过 | HTTP 200 | class exists in current JVM classpath |
| `v124-jndi` | `/api/jndi` | 通过 | HTTP 200 | JNDI 失败: JSONException: set property error, com.sun.rowset.JdbcRowSetImpl#autoCommit |
| `v124-bcel` | `/api/bcel` | 通过 | HTTP 200 | BCEL 失败: JSONException: autoType is not support. org.apache.tomcat.dbcp.dbcp2.BasicDataSource |
| `v124-templates` | `/api/templates` | 通过 | HTTP 200 | Templates 失败: JSONException: autoType is not support. com.sun.org.apache.xalan.internal.xsltc.trax.TemplatesImpl |
| `v147-jndi` | `/api/parse` | 通过 | HTTP 200 | 失败: JSONException: autoType is not support. java.lang.Class |
| `v147-bcel` | `/api/parse` | 通过 | HTTP 200 | 失败: JSONException: autoType is not support. java.lang.Class |
| `v147-mybatis` | `/api/parse` | 通过 | HTTP 200 | 失败: JSONException: autoType is not support. java.lang.Class |
| `v147-c3p0` | `/api/parse` | 通过 | HTTP 200 | 失败: JSONException: autoType is not support. java.lang.Class |
| `v160-commons-config-jndi` | `/api/parse` | 通过 | HTTP 200 | 失败: JSONException: autoType is not support. org.apache.commons.configuration.JNDIConfiguration |
| `v161-commons-config2-jndi` | `/api/parse` | 通过 | HTTP 200 | 失败: JSONException: autoType is not support. org.apache.commons.configuration2.JNDIConfiguration |
| `v167-shiro-jndi` | `/api/parse` | 通过 | HTTP 200 | 失败: JSONException: autoType is not support. org.apache.shiro.jndi.JndiObjectFactory |
| `v136-regex-dos` | `/api/parse` | 通过 | HTTP 200 | com.alibaba.fastjson.JSONObject |
| `v168-readfile` | `/api/parse` | 通过 | HTTP 200 | 失败: JSONException: set property error, org.apache.commons.io.input.CharSequenceReader#charSequence |
| `v168-readfile-dns` | `/api/parse` | 通过 | HTTP 200 | com.alibaba.fastjson.JSONObject |
| `v168-write-jdk11` | `/api/parse` | 通过 | HTTP 200 | 失败: JSONException: default constructor not found. class sun.rmi.server.MarshalOutputStream |
| `v168-write-jdk8` | `/api/parse` | 通过 | HTTP 200 | 失败: JSONException: create instance error, null, public org.apache.commons.io.output.FileWriterWithEncoding(java.io.File,java.lang.String,boolean) throws java.io.IOException |
| `v168-write-jdk8-cio28` | `/api/parse` | 通过 | HTTP 200 | com.alibaba.fastjson.JSONObject |
| `v168-lockable-dir` | `/api/parse` | 通过 | HTTP 200 | 失败: JSONException: create instance error, null, public org.apache.commons.io.output.LockableFileWriter(java.io.File,java.nio.charset.Charset,boolean,java.lang.String) throws java.i |
| `v168-write-jsp` | `/api/parse` | 通过 | HTTP 200 | com.alibaba.fastjson.JSONObject |
| `v168-mysql` | `/api/parse` | 通过 | HTTP 200 | 失败: JSONException: create instance error, null, public com.mysql.jdbc.JDBC4Connection(java.lang.String,int,java.util.Properties,java.lang.String,java.lang.String) throws java.sql.S |
| `v180-groovy` | `/api/parse` | 通过 | HTTP 200 | 失败: JSONException: set property error, org.codehaus.groovy.control.CompilationFailedException#unit |
| `v180-aspectj` | `/api/parse` | 通过 | HTTP 200 | org.aspectj.org.eclipse.jdt.internal.compiler.lookup.SourceTypeCollisionException |
| `waf-unicode` | `/api/parse` | 通过 | HTTP 200 | 失败: JSONException: set property error, com.sun.rowset.JdbcRowSetImpl#autoCommit |
| `waf-underscore` | `/api/parse` | 通过 | HTTP 200 | 失败: JSONException: set property error, com.sun.rowset.JdbcRowSetImpl#autoCommit |
| `waf-padding` | `/api/parse` | 通过 | HTTP 200 | 失败: JSONException: set property error, com.sun.rowset.JdbcRowSetImpl#autoCommit |
| `tool-encode-command` | `/api/tools/encode-command` | 通过 | HTTP 200 | 响应正常 |
| `tool-check-class` | `/api/tools/check-class` | 通过 | HTTP 200 | class exists in current JVM classpath |
