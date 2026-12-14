# Fastjson Version Matrix Test Report

- Time: 2026-07-10 14:13:23
- Target: `http://localhost:7070`
- Java home: `<JDK8_HOME>`
- Versions: `1.2.24, 1.2.47, 1.2.68, 1.2.80, 1.2.83`

## Summary

| Fastjson | Runtime JDK | Result |
|:---|:---|:---|
| `1.2.24` | `1.8.0_191` | `11/11 PASS, 8 manual` |
| `1.2.47` | `1.8.0_191` | `11/11 PASS, 8 manual` |
| `1.2.68` | `1.8.0_191` | `11/11 PASS, 4 manual` |
| `1.2.80` | `1.8.0_191` | `5/5 PASS, 5 manual` |
| `1.2.83` | `1.8.0_191` | `5/5 PASS, 3 manual` |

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
| `1.2.24` | `v168-readfile` | `/api/parse` | PASS | HTTP 200 | com.alibaba.fastjson.JSONObject |
| `1.2.24` | `v168-readfile-dns` | `/api/parse` | PASS | HTTP 200 | com.alibaba.fastjson.JSONObject |
| `1.2.24` | `v168-write-jdk11` | `/api/parse` | PASS | HTTP 200 | 失败: JSONException: default constructor not found. class sun.rmi.server.MarshalOutputStream |
| `1.2.24` | `v168-write-jdk8` | `/api/parse` | PASS | HTTP 200 | com.alibaba.fastjson.JSONObject |
| `1.2.24` | `v168-write-jsp` | `/api/parse` | PASS | HTTP 200 | com.alibaba.fastjson.JSONObject |
| `1.2.24` | `v168-mysql` | `/api/parse` | MANUAL_REQUIRED | - | requires fake MySQL service for full JDBC deserialization validation |
| `1.2.24` | `waf-unicode` | `/api/parse` | MANUAL_REQUIRED | - | JdbcRowSetImpl/JNDI style payload; requires live LDAP/RMI/JNDI service |
| `1.2.24` | `waf-padding` | `/api/parse` | MANUAL_REQUIRED | - | JdbcRowSetImpl/JNDI style payload; requires live LDAP/RMI/JNDI service |
| `1.2.47` | `detect-autoCloseable` | `/api/raw` | PASS | HTTP 200 | 未开启 autoType，未添加白名单 - 默认安全配置 |
| `1.2.47` | `detect-dnslog` | `/api/parse` | PASS | HTTP 200 | java.net.Inet4Address |
| `1.2.47` | `detect-err` | `/api/login` | PASS | HTTP 200 | 登录成功 username=null |
| `1.2.47` | `detect-dnslog-verify` | `/api/parse` | PASS | HTTP 200 | java.net.Inet4Address |
| `1.2.47` | `dep-detect` | `/api/parse` | PASS | HTTP 200 | 失败: JSONException: default constructor not found. class java.lang.Class |
| `1.2.47` | `dep-list` | `/api/tools/check-class` | PASS | HTTP 200 | 依赖存在：目标类可被当前 JVM 加载 |
| `1.2.47` | `v147-jndi` | `/api/parse` | MANUAL_REQUIRED | - | requires live LDAP/RMI/JNDI service; dummy localhost LDAP can block |
| `1.2.47` | `v147-bcel` | `/api/parse` | MANUAL_REQUIRED | - | real BCEL gadget execution; validate separately with project proof file |
| `1.2.47` | `v147-mybatis` | `/api/parse` | MANUAL_REQUIRED | - | real MyBatis/BCEL chain; validate separately with project proof file |
| `1.2.47` | `v147-c3p0` | `/api/parse` | MANUAL_REQUIRED | - | real second-deserialization chain; validate separately with project proof file |
| `1.2.47` | `v168-readfile` | `/api/parse` | PASS | HTTP 200 | com.alibaba.fastjson.JSONObject |
| `1.2.47` | `v168-readfile-dns` | `/api/parse` | PASS | HTTP 200 | com.alibaba.fastjson.JSONObject |
| `1.2.47` | `v168-write-jdk11` | `/api/parse` | PASS | HTTP 200 | 失败: JSONException: default constructor not found. class sun.rmi.server.MarshalOutputStream |
| `1.2.47` | `v168-write-jdk8` | `/api/parse` | PASS | HTTP 200 | com.alibaba.fastjson.JSONObject |
| `1.2.47` | `v168-write-jsp` | `/api/parse` | PASS | HTTP 200 | com.alibaba.fastjson.JSONObject |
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
| `1.2.68` | `v168-readfile` | `/api/parse` | PASS | HTTP 200 | com.alibaba.fastjson.JSONObject |
| `1.2.68` | `v168-readfile-dns` | `/api/parse` | PASS | HTTP 200 | com.alibaba.fastjson.JSONObject |
| `1.2.68` | `v168-write-jdk11` | `/api/parse` | PASS | HTTP 200 | 失败: JSONException: default constructor not found. class sun.rmi.server.MarshalOutputStream |
| `1.2.68` | `v168-write-jdk8` | `/api/parse` | PASS | HTTP 200 | com.alibaba.fastjson.JSONObject |
| `1.2.68` | `v168-write-jsp` | `/api/parse` | PASS | HTTP 200 | com.alibaba.fastjson.JSONObject |
| `1.2.68` | `v168-mysql` | `/api/parse` | MANUAL_REQUIRED | - | requires fake MySQL service for full JDBC deserialization validation |
| `1.2.68` | `waf-unicode` | `/api/parse` | MANUAL_REQUIRED | - | JdbcRowSetImpl/JNDI style payload; requires live LDAP/RMI/JNDI service |
| `1.2.68` | `waf-underscore` | `/api/parse` | MANUAL_REQUIRED | - | JdbcRowSetImpl/JNDI style payload; requires live LDAP/RMI/JNDI service |
| `1.2.68` | `waf-padding` | `/api/parse` | MANUAL_REQUIRED | - | JdbcRowSetImpl/JNDI style payload; requires live LDAP/RMI/JNDI service |
| `1.2.80` | `detect-autoCloseable` | `/api/raw` | PASS | HTTP 200 | 未开启 autoType，未添加白名单 - 默认安全配置 |
| `1.2.80` | `detect-dnslog` | `/api/parse` | PASS | HTTP 200 | java.net.Inet4Address |
| `1.2.80` | `detect-err` | `/api/login` | PASS | HTTP 200 | 登录成功 username=null |
| `1.2.80` | `dep-detect` | `/api/parse` | PASS | HTTP 200 | 失败: JSONException: autoType is not support. java.lang.Class |
| `1.2.80` | `dep-list` | `/api/tools/check-class` | PASS | HTTP 200 | 依赖存在：目标类可被当前 JVM 加载 |
| `1.2.80` | `v180-groovy` | `/api/parse` | MANUAL_REQUIRED | - | requires hosted Groovy class/service files for full validation |
| `1.2.80` | `v180-aspectj` | `/api/parse` | MANUAL_REQUIRED | - | real AspectJ file-read path; validate separately with controlled file target |
| `1.2.80` | `waf-unicode` | `/api/parse` | MANUAL_REQUIRED | - | JdbcRowSetImpl/JNDI style payload; requires live LDAP/RMI/JNDI service |
| `1.2.80` | `waf-underscore` | `/api/parse` | MANUAL_REQUIRED | - | JdbcRowSetImpl/JNDI style payload; requires live LDAP/RMI/JNDI service |
| `1.2.80` | `waf-padding` | `/api/parse` | MANUAL_REQUIRED | - | JdbcRowSetImpl/JNDI style payload; requires live LDAP/RMI/JNDI service |
| `1.2.83` | `detect-autoCloseable` | `/api/raw` | PASS | HTTP 200 | 未开启 autoType，未添加白名单 - 默认安全配置 |
| `1.2.83` | `detect-dnslog` | `/api/parse` | PASS | HTTP 200 | java.net.Inet4Address |
| `1.2.83` | `detect-err` | `/api/login` | PASS | HTTP 200 | 登录成功 username=null |
| `1.2.83` | `dep-detect` | `/api/parse` | PASS | HTTP 200 | 失败: JSONException: autoType is not support. java.lang.Class |
| `1.2.83` | `dep-list` | `/api/tools/check-class` | PASS | HTTP 200 | 依赖存在：目标类可被当前 JVM 加载 |
| `1.2.83` | `waf-unicode` | `/api/parse` | MANUAL_REQUIRED | - | JdbcRowSetImpl/JNDI style payload; requires live LDAP/RMI/JNDI service |
| `1.2.83` | `waf-underscore` | `/api/parse` | MANUAL_REQUIRED | - | JdbcRowSetImpl/JNDI style payload; requires live LDAP/RMI/JNDI service |
| `1.2.83` | `waf-padding` | `/api/parse` | MANUAL_REQUIRED | - | JdbcRowSetImpl/JNDI style payload; requires live LDAP/RMI/JNDI service |

## Manual Proof Follow-up

These entries remain `MANUAL_REQUIRED` in the automated matrix because the matrix runner intentionally avoids real gadget execution and proof-file writes.

| Fastjson | POC | Result | Evidence |
|:---|:---|:---|:---|
| `1.2.47` | `v147-bcel` | CONFIRMED | `poc-temp\write\v147-bcel-proof.txt` contains `FASTJSON_V147_BCEL_PROOF_20260710` |
| `1.2.47` | `v147-mybatis` | CONFIRMED | `poc-temp\write\v147-mybatis-single-proof.txt` contains `FASTJSON_V147_MYBATIS_SINGLE_PROOF_20260710` |
| `1.2.47` | `v147-c3p0` | CONFIRMED | `poc-temp\write\v147-c3p0-proof.txt` contains `FASTJSON_V147_C3P0_PROOF_20260710` |
