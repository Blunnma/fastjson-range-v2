---
id: detect-autoCloseable
title: AutoCloseable 畸形 JSON 报错探测 FastJSON 版本号
category: FastJSON 版本检测
navLabel: AutoCloseable 探版本
navOrder: 2
learnOrder: 3
difficulty: 入门
affected: 原始场景
scenario: detect-autoCloseable
businessEndpoint: /api/raw
businessField: prefs
summary: 发送 @type： java.lang.AutoCloseable 且故意缺少最后一个 } ，通过 Fastjson 语法异常中的 fastjson-version 判断精确版本号。注意 1.2.76+ 即使使用 1.2.80 也可能显示
source: 1.0.0
versions: all
---

# AutoCloseable 畸形 JSON 报错探测 FastJSON 版本号

## 概述
发送 @type: java.lang.AutoCloseable 且故意缺少最后一个 } ，通过 Fastjson 语法异常中的 fastjson-version 判断精确版本号。注意 1.2.76+ 即使使用 1.2.80 也可能显示 1.2.76。

## 场景信息
- 适用：所有版本
- 方式：畸形 JSON 报错回显

## 复现步骤
1. 阅读上方原理与场景信息；
2. 在右侧业务场景或专家模式（/api/raw）发送下方 Payload；
3. 观察验证面板（业务响应 / 产物 / beacon / 命令输出）。

## Payload（原始场景）
```json
{
  "@type": "java.lang.AutoCloseable"

```

## 说明
本篇由 1.0.0 原项目场景「AutoCloseable 畸形 JSON 报错探测 FastJSON 版本号」全量导入，保证知识条目完整；详细链级跟踪可在后续版本继续深化。

## 来源
- FastJSON 靶场 1.0.0 场景：`detect-autoCloseable`
- 默认端点：`/api/raw`
