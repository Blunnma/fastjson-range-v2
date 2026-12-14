---
id: v136-regex-dos
title: 正则 JSONPath 拒绝服务探测 (1.2.36~1.2.62)
category: FastJSON 1.2.60~1.2.67 特定链
navLabel: 1.2.36~1.2.62 DoS
navOrder: 15
learnOrder: 23
difficulty: 入门
affected: 原始场景
scenario: v136-regex-dos
businessEndpoint: /api/parse
businessField: prefs
summary: 文档中用于黑盒版本探测的拒绝服务 Payload。该类测试可能占用 CPU，靶场只做受控短超时验证，不做长时间压测。
source: 1.0.0
versions: 1.2.36~1.2.62
---

# 正则 JSONPath 拒绝服务探测 (1.2.36~1.2.62)

## 概述
文档中用于黑盒版本探测的拒绝服务 Payload。该类测试可能占用 CPU，靶场只做受控短超时验证，不做长时间压测。

## 场景信息
- 版本：1.2.36~1.2.62
- 条件：无额外依赖
- 风险：DoS

## 复现步骤
1. 阅读上方原理与场景信息；
2. 在右侧业务场景或专家模式（/api/parse）发送下方 Payload；
3. 观察验证面板（业务响应 / 产物 / beacon / 命令输出）。

## Payload（原始场景）
```json
{}
```

## 说明
本篇由 1.0.0 原项目场景「正则 JSONPath 拒绝服务探测 (1.2.36~1.2.62)」全量导入，保证知识条目完整；详细链级跟踪可在后续版本继续深化。

## 来源
- FastJSON 靶场 1.0.0 场景：`v136-regex-dos`
- 默认端点：`/api/parse`
