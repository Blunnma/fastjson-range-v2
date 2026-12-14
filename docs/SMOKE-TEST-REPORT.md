# FastJSON 靶场 v2 冒烟测试报告

- 时间：2026-12-14T12:13:55.498Z
- BASE_URL：http://<LAB_HOST_1>:7290
- 结果：**79/79 通过**，失败 0

| 用例 | 结果 | 详情 |
|---|---|---|
| version | ✅ PASS | {"mode":"range","rangeVersion":"1.2.47","buildTime":"20261214","businessBase":"","jdkVersion":"<HOSTNAME>","fastjsonVersion":"1.2.83","fastjsonLibraryVersion":"1.2.83","commonsIoVersion":"2.8.0","commonsIoLibraryVersion":"2.8.0","mysqlVersion":"8.0.19","mysqlLibraryVersion":"8.0.19","pid":"489110","port":7290} |
| knowledge/list | ✅ PASS | count=30 |
| article:aspectj-readfile | ✅ PASS | html=1020 |
| chain:aspectj-readfile | ✅ PASS | nodes=4 |
| chain-code:aspectj-readfile | ✅ PASS | 4/4 |
| article:autotype-basics | ✅ PASS | html=840 |
| article:bcel-class-bypass | ✅ PASS | html=1293 |
| chain:bcel-class-bypass | ✅ PASS | nodes=4 |
| chain-code:bcel-class-bypass | ✅ PASS | 4/4 |
| article:c3p0-hex | ✅ PASS | html=1157 |
| chain:c3p0-hex | ✅ PASS | nodes=4 |
| chain-code:c3p0-hex | ✅ PASS | 4/4 |
| article:commons-io-rw | ✅ PASS | html=1201 |
| chain:commons-io-rw | ✅ PASS | nodes=4 |
| chain-code:commons-io-rw | ✅ PASS | 4/4 |
| article:dep-detect | ✅ PASS | html=822 |
| article:detect-autoCloseable | ✅ PASS | html=747 |
| article:detect-dnslog | ✅ PASS | html=2254 |
| article:detect-err | ✅ PASS | html=741 |
| article:detection-defense | ✅ PASS | html=488 |
| article:dnslog-version-matrix | ✅ PASS | html=9256 |
| article:groovy-rce | ✅ PASS | html=1128 |
| chain:groovy-rce | ✅ PASS | nodes=4 |
| chain-code:groovy-rce | ✅ PASS | 4/4 |
| article:jndi-class-bypass | ✅ PASS | html=1025 |
| chain:jndi-class-bypass | ✅ PASS | nodes=5 |
| chain-code:jndi-class-bypass | ✅ PASS | 5/5 |
| article:mybatis-bcel | ✅ PASS | html=1027 |
| chain:mybatis-bcel | ✅ PASS | nodes=4 |
| chain-code:mybatis-bcel | ✅ PASS | 4/4 |
| article:mysql-jdbc | ✅ PASS | html=1328 |
| chain:mysql-jdbc | ✅ PASS | nodes=4 |
| chain-code:mysql-jdbc | ✅ PASS | 4/4 |
| article:templatesimpl-rce | ✅ PASS | html=1297 |
| chain:templatesimpl-rce | ✅ PASS | nodes=5 |
| chain-code:templatesimpl-rce | ✅ PASS | 5/5 |
| article:v136-regex-dos | ✅ PASS | html=646 |
| article:v160-commons-config-jndi | ✅ PASS | html=878 |
| chain:v160-commons-config-jndi | ✅ PASS | nodes=3 |
| chain-code:v160-commons-config-jndi | ✅ PASS | 3/3 |
| article:v161-commons-config2-jndi | ✅ PASS | html=844 |
| chain:v161-commons-config2-jndi | ✅ PASS | nodes=3 |
| chain-code:v161-commons-config2-jndi | ✅ PASS | 3/3 |
| article:v167-shiro-jndi | ✅ PASS | html=806 |
| chain:v167-shiro-jndi | ✅ PASS | nodes=3 |
| chain-code:v167-shiro-jndi | ✅ PASS | 3/3 |
| article:v168-lockable-dir | ✅ PASS | html=1133 |
| chain:v168-lockable-dir | ✅ PASS | nodes=3 |
| chain-code:v168-lockable-dir | ✅ PASS | 3/3 |
| article:v168-readfile-dns | ✅ PASS | html=1539 |
| article:v168-write-jdk11 | ✅ PASS | html=1331 |
| chain:v168-write-jdk11 | ✅ PASS | nodes=3 |
| chain-code:v168-write-jdk11 | ✅ PASS | 3/3 |
| article:v168-write-jdk8 | ✅ PASS | html=11806 |
| chain:v168-write-jdk8 | ✅ PASS | nodes=3 |
| chain-code:v168-write-jdk8 | ✅ PASS | 3/3 |
| article:v168-write-jsp | ✅ PASS | html=1411 |
| article:v183-jsontype | ✅ PASS | html=1164 |
| chain:v183-jsontype | ✅ PASS | nodes=3 |
| chain-code:v183-jsontype | ✅ PASS | 3/3 |
| article:version-matrix | ✅ PASS | html=573 |
| article:waf-padding | ✅ PASS | html=696 |
| article:waf-underscore | ✅ PASS | html=712 |
| article:waf-unicode | ✅ PASS | html=876 |
| chain-articles>=8 | ✅ PASS | chainArticles=16 |
| payload-sections | ✅ PASS | payloadArticles=27 |
| knowledge/validate | ✅ PASS | issues=0 |
| knowledge/search | ✅ PASS | hits=4 |
| knowledge/source | ✅ PASS | bytes=30119 |
| page:/app/shop | ✅ PASS | bytes=18562 |
| page:/app/login | ✅ PASS | bytes=10115 |
| page:/app/profile | ✅ PASS | bytes=12126 |
| shop-products | ✅ PASS | cards=12 |
| shop-search | ✅ PASS |  |
| api/login | ✅ PASS | {"success":true,"user":"demo_user","message":"登录成功，欢迎 demo_user"} |
| api/profile/save | ✅ PASS | {"success":true,"message":"资料已保存","parsedType":"com.alibaba.fastjson.JSONObject","keys":["theme"]} |
| api/order/query | ✅ PASS | {"success":true,"orders":[],"parsedType":"com.alibaba.fastjson.JSONObject"} |
| api/poc/run | ✅ PASS | rid=r1797250435478-a1474994 |
| profile-focus | ✅ PASS |  |
