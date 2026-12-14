---
id: detect-err
title: 报错探测是否存在 FastJSON（知识库报错法）
category: 鉴别 FastJSON
navLabel: 报错探FastJson
navOrder: 1
learnOrder: 2
difficulty: 入门
affected: 原始场景
scenario: detect-err
businessEndpoint: /api/login
businessField: prefs
summary: 对照知识库“鉴别 FastJson / 利用报错”：发送不闭合花括号、双引号错位或 @type 探针，通过响应中的 JSONException / syntax error / illegal identifier 判断后端是否由 Fast
source: 1.0.0
versions: all
---

# 报错探测是否存在 FastJSON（知识库报错法）

## 概述
对照知识库“鉴别 FastJson / 利用报错”：发送不闭合花括号、双引号错位或 @type 探针，通过响应中的 JSONException / syntax error / illegal identifier 判断后端是否由 Fastjson 解析。

## 场景信息
- 来源：Fastjson全版本检测及利用-Poc.md / 利用报错
- 方式：异常回显
- 默认端点：/api/login

## 复现步骤
1. 阅读上方原理与场景信息；
2. 在右侧业务场景或专家模式（/api/login）发送下方 Payload；
3. 观察验证面板（业务响应 / 产物 / beacon / 命令输出）。

## Payload（原始场景）
```json
{"name":"hello", "age":2
```

## 说明
本篇由 1.0.0 原项目场景「报错探测是否存在 FastJSON（知识库报错法）」全量导入，保证知识条目完整；详细链级跟踪可在后续版本继续深化。

## 来源
- FastJSON 靶场 1.0.0 场景：`detect-err`
- 默认端点：`/api/login`
