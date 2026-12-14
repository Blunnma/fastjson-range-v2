# FastJSON POC 兼容性矩阵
| POC | 1.2.24 | 1.2.47 | 1.2.68 | 1.2.83 |
|:---|:---|:---|:---|:---|
| `detect-autoCloseable` | ✅ | ✅ | ✅ | ✅ |
| `detect-dnslog` | 🔒 | 🔒 | 🔒 | 🔒 |
| `detect-err` | ✅ | ✅ | ✅ | ✅ |
| `detect-Inet4Address` | 🔒 | 🔒 | 🔒 | 🔒 |
| `dep-Character` | 🔒 | 🔒 | 🔒 | 🔒 |
| `v124-jndi` | 🔒 | 🔒 | 🔒 | 🔒 |
| `v124-bcel` | 🔒 | 🔒 | 🔒 | 🔒 |
| `v124-templates` | 🔒 | 🔒 | 🔒 | 🔒 |
| `v147-jndi-bypass` | 🔒 | 🔒 | 🔒 | 🔒 |
| `v147-bcel-bypass` | ✅ | ✅ | 🔒 | 🔒 |
| `v147-c3p0` | 🔒 | 🔒 | 🔒 | 🔒 |
| `v168-readfile` | 🔒 | 🔒 | 🔒 | 🔒 |
| `v168-write` | 🔒 | 🔒 | 🔒 | 🔒 |
| `v168-mysql` | 🔒 | 🔒 | 🔒 | 🔒 |
| `v180-groovy` | ✅ | 🔒 | 🔒 | 🔒 |
| `v180-aspectj` | ✅ | ✅ | ✅ | 🔒 |
| `waf-unicode` | 🔒 | 🔒 | 🔒 | 🔒 |
| `waf-underscore` | 🔒 | 🔒 | 🔒 | 🔒 |

## 详细结果

### fastjson 1.2.24
| POC | 结果 | 详情 |
|:---|:---|:---|
| `detect-autoCloseable` | ✅ PASSED | 解析类型: com.alibaba.fastjson.JSONObject |
| `detect-dnslog` | 🔒 BLOCKED | autoType 被拦截 |
| `detect-err` | ✅ PASSED | 解析类型: JSONObject |
| `detect-Inet4Address` | 🔒 BLOCKED | autoType 被拦截 |
| `dep-Character` | 🔒 BLOCKED | autoType 被拦截 |
| `v124-jndi` | 🔒 BLOCKED | autoType 被拦截 |
| `v124-bcel` | 🔒 BLOCKED | autoType 被拦截 |
| `v124-templates` | 🔒 BLOCKED | autoType 被拦截 |
| `v147-jndi-bypass` | 🔒 BLOCKED | autoType 被拦截 |
| `v147-bcel-bypass` | ✅ PASSED | 类被成功实例化 |
| `v147-c3p0` | 🔒 BLOCKED | autoType 被拦截 |
| `v168-readfile` | 🔒 BLOCKED | autoType 被拦截 |
| `v168-write` | 🔒 BLOCKED | autoType 被拦截 |
| `v168-mysql` | 🔒 BLOCKED | autoType 被拦截 |
| `v180-groovy` | ✅ PASSED | 解析类型: com.alibaba.fastjson.JSONObject |
| `v180-aspectj` | ✅ PASSED | 解析类型: com.alibaba.fastjson.JSONObject |
| `waf-unicode` | 🔒 BLOCKED | autoType 被拦截 |
| `waf-underscore` | 🔒 BLOCKED | autoType 被拦截 |

### fastjson 1.2.47
| POC | 结果 | 详情 |
|:---|:---|:---|
| `detect-autoCloseable` | ✅ PASSED | 解析类型: com.alibaba.fastjson.JSONObject |
| `detect-dnslog` | 🔒 BLOCKED | autoType 被拦截 |
| `detect-err` | ✅ PASSED | 解析类型: JSONObject |
| `detect-Inet4Address` | 🔒 BLOCKED | autoType 被拦截 |
| `dep-Character` | 🔒 BLOCKED | autoType 被拦截 |
| `v124-jndi` | 🔒 BLOCKED | autoType 被拦截 |
| `v124-bcel` | 🔒 BLOCKED | autoType 被拦截 |
| `v124-templates` | 🔒 BLOCKED | autoType 被拦截 |
| `v147-jndi-bypass` | 🔒 BLOCKED | autoType 被拦截 |
| `v147-bcel-bypass` | ✅ PASSED | 类被成功实例化 |
| `v147-c3p0` | 🔒 BLOCKED | autoType 被拦截 |
| `v168-readfile` | 🔒 BLOCKED | autoType 被拦截 |
| `v168-write` | 🔒 BLOCKED | autoType 被拦截 |
| `v168-mysql` | 🔒 BLOCKED | autoType 被拦截 |
| `v180-groovy` | 🔒 BLOCKED | autoType 被拦截 |
| `v180-aspectj` | ✅ PASSED | 解析类型: com.alibaba.fastjson.JSONObject |
| `waf-unicode` | 🔒 BLOCKED | autoType 被拦截 |
| `waf-underscore` | 🔒 BLOCKED | autoType 被拦截 |

### fastjson 1.2.68
| POC | 结果 | 详情 |
|:---|:---|:---|
| `detect-autoCloseable` | ✅ PASSED | 解析类型: com.alibaba.fastjson.JSONObject |
| `detect-dnslog` | 🔒 BLOCKED | autoType 被拦截 |
| `detect-err` | ✅ PASSED | 解析类型: JSONObject |
| `detect-Inet4Address` | 🔒 BLOCKED | autoType 被拦截 |
| `dep-Character` | 🔒 BLOCKED | autoType 被拦截 |
| `v124-jndi` | 🔒 BLOCKED | autoType 被拦截 |
| `v124-bcel` | 🔒 BLOCKED | autoType 被拦截 |
| `v124-templates` | 🔒 BLOCKED | autoType 被拦截 |
| `v147-jndi-bypass` | 🔒 BLOCKED | autoType 被拦截 |
| `v147-bcel-bypass` | 🔒 BLOCKED | autoType 被拦截 |
| `v147-c3p0` | 🔒 BLOCKED | autoType 被拦截 |
| `v168-readfile` | 🔒 BLOCKED | autoType 被拦截 |
| `v168-write` | 🔒 BLOCKED | autoType 被拦截 |
| `v168-mysql` | 🔒 BLOCKED | autoType 被拦截 |
| `v180-groovy` | 🔒 BLOCKED | autoType 被拦截 |
| `v180-aspectj` | ✅ PASSED | 解析类型: com.alibaba.fastjson.JSONObject |
| `waf-unicode` | 🔒 BLOCKED | autoType 被拦截 |
| `waf-underscore` | 🔒 BLOCKED | autoType 被拦截 |

### fastjson 1.2.83
| POC | 结果 | 详情 |
|:---|:---|:---|
| `detect-autoCloseable` | ✅ PASSED | 解析类型: com.alibaba.fastjson.JSONObject |
| `detect-dnslog` | 🔒 BLOCKED | autoType 被拦截 |
| `detect-err` | ✅ PASSED | 解析类型: JSONObject |
| `detect-Inet4Address` | 🔒 BLOCKED | autoType 被拦截 |
| `dep-Character` | 🔒 BLOCKED | autoType 被拦截 |
| `v124-jndi` | 🔒 BLOCKED | autoType 被拦截 |
| `v124-bcel` | 🔒 BLOCKED | autoType 被拦截 |
| `v124-templates` | 🔒 BLOCKED | autoType 被拦截 |
| `v147-jndi-bypass` | 🔒 BLOCKED | autoType 被拦截 |
| `v147-bcel-bypass` | 🔒 BLOCKED | autoType 被拦截 |
| `v147-c3p0` | 🔒 BLOCKED | autoType 被拦截 |
| `v168-readfile` | 🔒 BLOCKED | autoType 被拦截 |
| `v168-write` | 🔒 BLOCKED | autoType 被拦截 |
| `v168-mysql` | 🔒 BLOCKED | autoType 被拦截 |
| `v180-groovy` | 🔒 BLOCKED | autoType 被拦截 |
| `v180-aspectj` | 🔒 BLOCKED | autoType 被拦截 |
| `waf-unicode` | 🔒 BLOCKED | autoType 被拦截 |
| `waf-underscore` | 🔒 BLOCKED | autoType 被拦截 |
