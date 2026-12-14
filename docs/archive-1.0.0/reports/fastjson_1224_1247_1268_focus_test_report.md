# Fastjson Version Matrix Test Report

- Time: 2026-07-12 12:15:11
- Target: `http://localhost:7070`
- Java home: `<JDK8_HOME>`
- Versions: `1.2.24, 1.2.47, 1.2.68`

## Summary

| Fastjson | Runtime JDK | Result |
|:---|:---|:---|
| `1.2.24` | `1.8.0_191` | `6/6 PASS, 7 manual` |
| `1.2.47` | `1.8.0_191` | `8/9 PASS, 8 manual` |
| `1.2.68` | `1.8.0_191` | `8/10 PASS, 5 manual` |

## Details

| Fastjson | POC | Endpoint | Result | HTTP | Detail |
|:---|:---|:---|:---|:---|:---|
| `1.2.24` | `detect-autoCloseable` | `/api/raw` | PASS | HTTP 200 | 未开启 autoType，未添加白名单 - 默认安全配置 |
| `1.2.24` | `detect-dnslog` | `/api/parse` | PASS | HTTP 200 | java.net.Inet4Address |
| `1.2.24` | `detect-err` | `/api/login` | PASS | HTTP 200 | 登录成功 username=null |
| `1.2.24` | `detect-dnslog-verify` | `/api/parse` | PASS | HTTP 200 | java.net.Inet4Address |
| `1.2.24` | `dep-detect` | `/api/parse` | PASS | HTTP 200 | java.lang.Class |
| `1.2.24` | `dep-list` | `/api/tools/check-class` | PASS | HTTP 200 | 依赖存在：目标类可被当前 JVM 加载 |
| `1.2.24` | `v124-jndi` | `/api/jndi` | MANUAL_REQUIRED | - | requires live LDAP/RMI/JNDI service; dummy localhost LDAP can block |
| `1.2.24` | `v124-bcel` | `/api/bcel` | MANUAL_REQUIRED | - | real BCEL gadget execution; validate separately with project proof file |
| `1.2.24` | `v124-templates` | `/api/templates` | MANUAL_REQUIRED | - | real TemplatesImpl bytecode path; validate separately with project proof file |
| `1.2.24` | `v147-jndi` | `/api/parse` | MANUAL_REQUIRED | - | requires live LDAP/RMI/JNDI service; dummy localhost LDAP can block |
| `1.2.24` | `v147-c3p0` | `/api/parse` | MANUAL_REQUIRED | - | real second-deserialization chain; validate separately with project proof file |
| `1.2.24` | `waf-unicode` | `/api/parse` | MANUAL_REQUIRED | - | JdbcRowSetImpl/JNDI style payload; requires live LDAP/RMI/JNDI service |
| `1.2.24` | `waf-padding` | `/api/parse` | MANUAL_REQUIRED | - | JdbcRowSetImpl/JNDI style payload; requires live LDAP/RMI/JNDI service |
| `1.2.47` | `detect-autoCloseable` | `/api/raw` | PASS | HTTP 200 | 未开启 autoType，未添加白名单 - 默认安全配置 |
| `1.2.47` | `detect-dnslog` | `/api/parse` | PASS | HTTP 200 | java.net.Inet4Address |
| `1.2.47` | `detect-err` | `/api/login` | PASS | HTTP 200 | 登录成功 username=null |
| `1.2.47` | `detect-dnslog-verify` | `/api/parse` | PASS | HTTP 200 | java.net.Inet4Address |
| `1.2.47` | `dep-detect` | `/api/parse` | PASS | HTTP 200 | java.lang.Class |
| `1.2.47` | `dep-list` | `/api/tools/check-class` | PASS | HTTP 200 | 依赖存在：目标类可被当前 JVM 加载 |
| `1.2.47` | `v147-jndi` | `/api/parse` | MANUAL_REQUIRED | - | requires live LDAP/RMI/JNDI service; dummy localhost LDAP can block |
| `1.2.47` | `v147-bcel` | `/api/parse` | MANUAL_REQUIRED | - | real BCEL gadget execution; validate separately with project proof file |
| `1.2.47` | `v147-mybatis` | `/api/parse` | MANUAL_REQUIRED | - | real MyBatis/BCEL chain; validate separately with project proof file |
| `1.2.47` | `v147-c3p0` | `/api/parse` | MANUAL_REQUIRED | - | real second-deserialization chain; validate separately with project proof file |
| `1.2.47` | `v136-regex-dos` | `/api/parse` | PASS | HTTP 200 | com.alibaba.fastjson.JSONObject |
| `1.2.47` | `v168-write-jdk8` | `/api/parse` | FAIL | - | invalid JSON: Unexpected UTF-8 BOM (decode using utf-8-sig): line 1 column 1 (char 0) |
| `1.2.47` | `v168-lockable-dir` | `/api/parse` | PASS | HTTP 200 | 失败: JSONException: create instance error, null, public org.apache.commons.io.output.LockableFileWriter(java.io.File,java.nio.charset.Charset,boolean,java.lang.String) throws java.i |
| `1.2.47` | `v168-mysql` | `/api/parse` | MANUAL_REQUIRED | - | requires fake MySQL service for full JDBC deserialization validation |
| `1.2.47` | `waf-unicode` | `/api/parse` | MANUAL_REQUIRED | - | JdbcRowSetImpl/JNDI style payload; requires live LDAP/RMI/JNDI service |
| `1.2.47` | `waf-underscore` | `/api/parse` | MANUAL_REQUIRED | - | JdbcRowSetImpl/JNDI style payload; requires live LDAP/RMI/JNDI service |
| `1.2.47` | `waf-padding` | `/api/parse` | MANUAL_REQUIRED | - | JdbcRowSetImpl/JNDI style payload; requires live LDAP/RMI/JNDI service |
| `1.2.68` | `detect-autoCloseable` | `/api/raw` | PASS | HTTP 200 | 未开启 autoType，未添加白名单 - 默认安全配置 |
| `1.2.68` | `detect-dnslog` | `/api/parse` | PASS | HTTP 200 | java.net.Inet4Address |
| `1.2.68` | `detect-err` | `/api/login` | PASS | HTTP 200 | 登录成功 username=null |
| `1.2.68` | `detect-dnslog-verify` | `/api/parse` | PASS | HTTP 200 | java.net.Inet4Address |
| `1.2.68` | `dep-detect` | `/api/parse` | PASS | HTTP 200 | 失败: JSONException: autoType is not support. java.lang.Class |
| `1.2.68` | `dep-list` | `/api/tools/check-class` | PASS | HTTP 200 | 依赖存在：目标类可被当前 JVM 加载 |
| `1.2.68` | `v168-readfile` | `/api/parse` | FAIL | - | invalid JSON: Expecting ',' delimiter: line 27 column 34 (char 734) |
| `1.2.68` | `v168-readfile-dns` | `/api/parse` | PASS | HTTP 200 | com.alibaba.fastjson.JSONObject |
| `1.2.68` | `v168-write-jdk8` | `/api/parse` | FAIL | - | invalid JSON: Unexpected UTF-8 BOM (decode using utf-8-sig): line 1 column 1 (char 0) |
| `1.2.68` | `v168-lockable-dir` | `/api/parse` | PASS | HTTP 200 | 失败: JSONException: create instance error, null, public org.apache.commons.io.output.LockableFileWriter(java.io.File,java.nio.charset.Charset,boolean,java.lang.String) throws java.i |
| `1.2.68` | `v168-mysql` | `/api/parse` | MANUAL_REQUIRED | - | requires fake MySQL service for full JDBC deserialization validation |
| `1.2.68` | `v180-aspectj` | `/api/parse` | MANUAL_REQUIRED | - | real AspectJ file-read path; validate separately with controlled file target |
| `1.2.68` | `waf-unicode` | `/api/parse` | MANUAL_REQUIRED | - | JdbcRowSetImpl/JNDI style payload; requires live LDAP/RMI/JNDI service |
| `1.2.68` | `waf-underscore` | `/api/parse` | MANUAL_REQUIRED | - | JdbcRowSetImpl/JNDI style payload; requires live LDAP/RMI/JNDI service |
| `1.2.68` | `waf-padding` | `/api/parse` | MANUAL_REQUIRED | - | JdbcRowSetImpl/JNDI style payload; requires live LDAP/RMI/JNDI service |
