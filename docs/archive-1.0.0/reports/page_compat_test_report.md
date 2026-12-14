# 页面兼容性标签测试报告

- 测试时间: 2026-10-15 15:47:11
- 目标地址: `http://localhost:7070`
- 当前 FastJSON: `1.2.83`
- FastJSON 内部版本: `1.2.83`
- 当前 JDK: `17.0.12`
- 测试结果: `失败`

| JDK | FastJSON | Commons-IO | 默认 POC | 可用数量 | 灰色预览数量 |
|:---|:---|:---|:---|---:|---:|
| `1.8.0_191` | `1.2.24` | `2.6` | `v124-jndi` | 13 | 16 |
| `1.8.0_191` | `1.2.24` | `2.8.0` | `v124-jndi` | 13 | 16 |
| `1.8.0_191` | `1.2.47` | `2.6` | `v147-jndi` | 16 | 13 |
| `1.8.0_191` | `1.2.47` | `2.8.0` | `v147-jndi` | 16 | 13 |
| `1.8.0_191` | `1.2.68` | `2.6` | `v168-readfile` | 15 | 14 |
| `1.8.0_191` | `1.2.68` | `2.8.0` | `v168-readfile` | 15 | 14 |
| `1.8.0_191` | `1.2.80` | `2.6` | `v168-mysql` | 11 | 18 |
| `1.8.0_191` | `1.2.80` | `2.8.0` | `v168-mysql` | 11 | 18 |
| `1.8.0_191` | `1.2.83` | `2.6` | `v168-mysql` | 10 | 19 |
| `1.8.0_191` | `1.2.83` | `2.8.0` | `v168-mysql` | 10 | 19 |
| `11.0.2` | `1.2.24` | `2.6` | `v124-jndi` | 13 | 16 |
| `11.0.2` | `1.2.24` | `2.8.0` | `v124-jndi` | 13 | 16 |
| `11.0.2` | `1.2.47` | `2.6` | `v147-jndi` | 15 | 14 |
| `11.0.2` | `1.2.47` | `2.8.0` | `v147-jndi` | 15 | 14 |
| `11.0.2` | `1.2.68` | `2.6` | `v168-readfile` | 14 | 15 |
| `11.0.2` | `1.2.68` | `2.8.0` | `v168-readfile` | 14 | 15 |
| `11.0.2` | `1.2.80` | `2.6` | `v168-mysql` | 11 | 18 |
| `11.0.2` | `1.2.80` | `2.8.0` | `v168-mysql` | 11 | 18 |
| `11.0.2` | `1.2.83` | `2.6` | `v168-mysql` | 10 | 19 |
| `11.0.2` | `1.2.83` | `2.8.0` | `v168-mysql` | 10 | 19 |
| `17.0.12` | `1.2.24` | `2.6` | `v124-jndi` | 13 | 16 |
| `17.0.12` | `1.2.24` | `2.8.0` | `v124-jndi` | 13 | 16 |
| `17.0.12` | `1.2.47` | `2.6` | `v147-jndi` | 15 | 14 |
| `17.0.12` | `1.2.47` | `2.8.0` | `v147-jndi` | 15 | 14 |
| `17.0.12` | `1.2.68` | `2.6` | `v168-mysql` | 11 | 18 |
| `17.0.12` | `1.2.68` | `2.8.0` | `v168-mysql` | 11 | 18 |
| `17.0.12` | `1.2.80` | `2.6` | `v168-mysql` | 11 | 18 |
| `17.0.12` | `1.2.80` | `2.8.0` | `v168-mysql` | 11 | 18 |
| `17.0.12` | `1.2.83` | `2.6` | `v168-mysql` | 10 | 19 |
| `17.0.12` | `1.2.83` | `2.8.0` | `v168-mysql` | 10 | 19 |

## 各组合可用 POC

- JDK `1.8.0_191` / Fastjson `1.2.24` / Commons-IO `2.6` 默认 `v124-jndi`: `detect-autoCloseable`, `detect-dnslog`, `detect-err`, `detect-dnslog-verify`, `dep-detect`, `dep-list`, `v124-jndi`, `v124-bcel`, `v124-templates`, `v147-jndi`, `v147-c3p0`, `waf-unicode`, `waf-padding`
- JDK `1.8.0_191` / Fastjson `1.2.24` / Commons-IO `2.8.0` 默认 `v124-jndi`: `detect-autoCloseable`, `detect-dnslog`, `detect-err`, `detect-dnslog-verify`, `dep-detect`, `dep-list`, `v124-jndi`, `v124-bcel`, `v124-templates`, `v147-jndi`, `v147-c3p0`, `waf-unicode`, `waf-padding`
- JDK `1.8.0_191` / Fastjson `1.2.47` / Commons-IO `2.6` 默认 `v147-jndi`: `detect-autoCloseable`, `detect-dnslog`, `detect-err`, `detect-dnslog-verify`, `dep-detect`, `dep-list`, `v147-jndi`, `v147-bcel`, `v147-mybatis`, `v147-c3p0`, `v136-regex-dos`, `v168-write-jdk8`, `v168-mysql`, `waf-unicode`, `waf-underscore`, `waf-padding`
- JDK `1.8.0_191` / Fastjson `1.2.47` / Commons-IO `2.8.0` 默认 `v147-jndi`: `detect-autoCloseable`, `detect-dnslog`, `detect-err`, `detect-dnslog-verify`, `dep-detect`, `dep-list`, `v147-jndi`, `v147-bcel`, `v147-mybatis`, `v147-c3p0`, `v136-regex-dos`, `v168-write-jdk8`, `v168-mysql`, `waf-unicode`, `waf-underscore`, `waf-padding`
- JDK `1.8.0_191` / Fastjson `1.2.68` / Commons-IO `2.6` 默认 `v168-readfile`: `detect-autoCloseable`, `detect-dnslog`, `detect-err`, `detect-dnslog-verify`, `dep-detect`, `dep-list`, `v168-readfile`, `v168-readfile-dns`, `v168-write-jdk8`, `v168-lockable-dir`, `v168-mysql`, `v180-aspectj`, `waf-unicode`, `waf-underscore`, `waf-padding`
- JDK `1.8.0_191` / Fastjson `1.2.68` / Commons-IO `2.8.0` 默认 `v168-readfile`: `detect-autoCloseable`, `detect-dnslog`, `detect-err`, `detect-dnslog-verify`, `dep-detect`, `dep-list`, `v168-readfile`, `v168-readfile-dns`, `v168-write-jdk8`, `v168-lockable-dir`, `v168-mysql`, `v180-aspectj`, `waf-unicode`, `waf-underscore`, `waf-padding`
- JDK `1.8.0_191` / Fastjson `1.2.80` / Commons-IO `2.6` 默认 `v168-mysql`: `detect-autoCloseable`, `detect-dnslog`, `detect-err`, `dep-detect`, `dep-list`, `v168-mysql`, `v180-groovy`, `v180-aspectj`, `waf-unicode`, `waf-underscore`, `waf-padding`
- JDK `1.8.0_191` / Fastjson `1.2.80` / Commons-IO `2.8.0` 默认 `v168-mysql`: `detect-autoCloseable`, `detect-dnslog`, `detect-err`, `dep-detect`, `dep-list`, `v168-mysql`, `v180-groovy`, `v180-aspectj`, `waf-unicode`, `waf-underscore`, `waf-padding`
- JDK `1.8.0_191` / Fastjson `1.2.83` / Commons-IO `2.6` 默认 `v168-mysql`: `detect-autoCloseable`, `detect-dnslog`, `detect-err`, `dep-detect`, `dep-list`, `v168-mysql`, `v180-groovy`, `waf-unicode`, `waf-underscore`, `waf-padding`
- JDK `1.8.0_191` / Fastjson `1.2.83` / Commons-IO `2.8.0` 默认 `v168-mysql`: `detect-autoCloseable`, `detect-dnslog`, `detect-err`, `dep-detect`, `dep-list`, `v168-mysql`, `v180-groovy`, `waf-unicode`, `waf-underscore`, `waf-padding`
- JDK `11.0.2` / Fastjson `1.2.24` / Commons-IO `2.6` 默认 `v124-jndi`: `detect-autoCloseable`, `detect-dnslog`, `detect-err`, `detect-dnslog-verify`, `dep-detect`, `dep-list`, `v124-jndi`, `v124-bcel`, `v124-templates`, `v147-jndi`, `v147-c3p0`, `waf-unicode`, `waf-padding`
- JDK `11.0.2` / Fastjson `1.2.24` / Commons-IO `2.8.0` 默认 `v124-jndi`: `detect-autoCloseable`, `detect-dnslog`, `detect-err`, `detect-dnslog-verify`, `dep-detect`, `dep-list`, `v124-jndi`, `v124-bcel`, `v124-templates`, `v147-jndi`, `v147-c3p0`, `waf-unicode`, `waf-padding`
- JDK `11.0.2` / Fastjson `1.2.47` / Commons-IO `2.6` 默认 `v147-jndi`: `detect-autoCloseable`, `detect-dnslog`, `detect-err`, `detect-dnslog-verify`, `dep-detect`, `dep-list`, `v147-jndi`, `v147-bcel`, `v147-mybatis`, `v147-c3p0`, `v136-regex-dos`, `v168-mysql`, `waf-unicode`, `waf-underscore`, `waf-padding`
- JDK `11.0.2` / Fastjson `1.2.47` / Commons-IO `2.8.0` 默认 `v147-jndi`: `detect-autoCloseable`, `detect-dnslog`, `detect-err`, `detect-dnslog-verify`, `dep-detect`, `dep-list`, `v147-jndi`, `v147-bcel`, `v147-mybatis`, `v147-c3p0`, `v136-regex-dos`, `v168-mysql`, `waf-unicode`, `waf-underscore`, `waf-padding`
- JDK `11.0.2` / Fastjson `1.2.68` / Commons-IO `2.6` 默认 `v168-readfile`: `detect-autoCloseable`, `detect-dnslog`, `detect-err`, `detect-dnslog-verify`, `dep-detect`, `dep-list`, `v168-readfile`, `v168-readfile-dns`, `v168-write-jdk11`, `v168-mysql`, `v180-aspectj`, `waf-unicode`, `waf-underscore`, `waf-padding`
- JDK `11.0.2` / Fastjson `1.2.68` / Commons-IO `2.8.0` 默认 `v168-readfile`: `detect-autoCloseable`, `detect-dnslog`, `detect-err`, `detect-dnslog-verify`, `dep-detect`, `dep-list`, `v168-readfile`, `v168-readfile-dns`, `v168-write-jdk11`, `v168-mysql`, `v180-aspectj`, `waf-unicode`, `waf-underscore`, `waf-padding`
- JDK `11.0.2` / Fastjson `1.2.80` / Commons-IO `2.6` 默认 `v168-mysql`: `detect-autoCloseable`, `detect-dnslog`, `detect-err`, `dep-detect`, `dep-list`, `v168-mysql`, `v180-groovy`, `v180-aspectj`, `waf-unicode`, `waf-underscore`, `waf-padding`
- JDK `11.0.2` / Fastjson `1.2.80` / Commons-IO `2.8.0` 默认 `v168-mysql`: `detect-autoCloseable`, `detect-dnslog`, `detect-err`, `dep-detect`, `dep-list`, `v168-mysql`, `v180-groovy`, `v180-aspectj`, `waf-unicode`, `waf-underscore`, `waf-padding`
- JDK `11.0.2` / Fastjson `1.2.83` / Commons-IO `2.6` 默认 `v168-mysql`: `detect-autoCloseable`, `detect-dnslog`, `detect-err`, `dep-detect`, `dep-list`, `v168-mysql`, `v180-groovy`, `waf-unicode`, `waf-underscore`, `waf-padding`
- JDK `11.0.2` / Fastjson `1.2.83` / Commons-IO `2.8.0` 默认 `v168-mysql`: `detect-autoCloseable`, `detect-dnslog`, `detect-err`, `dep-detect`, `dep-list`, `v168-mysql`, `v180-groovy`, `waf-unicode`, `waf-underscore`, `waf-padding`
- JDK `17.0.12` / Fastjson `1.2.24` / Commons-IO `2.6` 默认 `v124-jndi`: `detect-autoCloseable`, `detect-dnslog`, `detect-err`, `detect-dnslog-verify`, `dep-detect`, `dep-list`, `v124-jndi`, `v124-bcel`, `v124-templates`, `v147-jndi`, `v147-c3p0`, `waf-unicode`, `waf-padding`
- JDK `17.0.12` / Fastjson `1.2.24` / Commons-IO `2.8.0` 默认 `v124-jndi`: `detect-autoCloseable`, `detect-dnslog`, `detect-err`, `detect-dnslog-verify`, `dep-detect`, `dep-list`, `v124-jndi`, `v124-bcel`, `v124-templates`, `v147-jndi`, `v147-c3p0`, `waf-unicode`, `waf-padding`
- JDK `17.0.12` / Fastjson `1.2.47` / Commons-IO `2.6` 默认 `v147-jndi`: `detect-autoCloseable`, `detect-dnslog`, `detect-err`, `detect-dnslog-verify`, `dep-detect`, `dep-list`, `v147-jndi`, `v147-bcel`, `v147-mybatis`, `v147-c3p0`, `v136-regex-dos`, `v168-mysql`, `waf-unicode`, `waf-underscore`, `waf-padding`
- JDK `17.0.12` / Fastjson `1.2.47` / Commons-IO `2.8.0` 默认 `v147-jndi`: `detect-autoCloseable`, `detect-dnslog`, `detect-err`, `detect-dnslog-verify`, `dep-detect`, `dep-list`, `v147-jndi`, `v147-bcel`, `v147-mybatis`, `v147-c3p0`, `v136-regex-dos`, `v168-mysql`, `waf-unicode`, `waf-underscore`, `waf-padding`
- JDK `17.0.12` / Fastjson `1.2.68` / Commons-IO `2.6` 默认 `v168-mysql`: `detect-autoCloseable`, `detect-dnslog`, `detect-err`, `detect-dnslog-verify`, `dep-detect`, `dep-list`, `v168-mysql`, `v180-aspectj`, `waf-unicode`, `waf-underscore`, `waf-padding`
- JDK `17.0.12` / Fastjson `1.2.68` / Commons-IO `2.8.0` 默认 `v168-mysql`: `detect-autoCloseable`, `detect-dnslog`, `detect-err`, `detect-dnslog-verify`, `dep-detect`, `dep-list`, `v168-mysql`, `v180-aspectj`, `waf-unicode`, `waf-underscore`, `waf-padding`
- JDK `17.0.12` / Fastjson `1.2.80` / Commons-IO `2.6` 默认 `v168-mysql`: `detect-autoCloseable`, `detect-dnslog`, `detect-err`, `dep-detect`, `dep-list`, `v168-mysql`, `v180-groovy`, `v180-aspectj`, `waf-unicode`, `waf-underscore`, `waf-padding`
- JDK `17.0.12` / Fastjson `1.2.80` / Commons-IO `2.8.0` 默认 `v168-mysql`: `detect-autoCloseable`, `detect-dnslog`, `detect-err`, `dep-detect`, `dep-list`, `v168-mysql`, `v180-groovy`, `v180-aspectj`, `waf-unicode`, `waf-underscore`, `waf-padding`
- JDK `17.0.12` / Fastjson `1.2.83` / Commons-IO `2.6` 默认 `v168-mysql`: `detect-autoCloseable`, `detect-dnslog`, `detect-err`, `dep-detect`, `dep-list`, `v168-mysql`, `v180-groovy`, `waf-unicode`, `waf-underscore`, `waf-padding`
- JDK `17.0.12` / Fastjson `1.2.83` / Commons-IO `2.8.0` 默认 `v168-mysql`: `detect-autoCloseable`, `detect-dnslog`, `detect-err`, `dep-detect`, `dep-list`, `v168-mysql`, `v180-groovy`, `waf-unicode`, `waf-underscore`, `waf-padding`

## 失败项

- 缺少页面逻辑: 工具中心：发包配置
- 缺少页面逻辑: ④ JSP 字符串格式化
- 缺少页面逻辑: fileStatusPanel
