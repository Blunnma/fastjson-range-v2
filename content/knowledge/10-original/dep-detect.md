---
id: dep-detect
title: 依赖探测 / Classpath 枚举
category: 依赖探测 (Classpath 枚举)
navLabel: 依赖探测
navOrder: 4
learnOrder: 5
difficulty: 入门
affected: 原始场景
scenario: dep-detect
businessEndpoint: /api/parse
businessField: prefs
summary: 通过 /api/tools/check-class 不初始化加载类，并辅助生成 java.lang.Class Fastjson 探测 Payload。支持单类检测、常用依赖标签和批量枚举；返回类加载器、jar/代码位置和包版本信息。注意：
source: 1.0.0
versions: all
---

# 依赖探测 / Classpath 枚举

## 概述
通过 /api/tools/check-class 不初始化加载类，并辅助生成 java.lang.Class Fastjson 探测 Payload。支持单类检测、常用依赖标签和批量枚举；返回类加载器、jar/代码位置和包版本信息。注意：类存在只代表环境条件满足一部分，不等于漏洞一定可利用。

## 场景信息
- 探测方式：单类检测 / 常用依赖批量枚举
- 判断：exists=true 或 parsedType=java.lang.Class

## 复现步骤
1. 阅读上方原理与场景信息；
2. 在右侧业务场景或专家模式（/api/parse）发送下方 Payload；
3. 观察验证面板（业务响应 / 产物 / beacon / 命令输出）。

## Payload（原始场景）
```json
{
  "@type": "java.lang.Class",
  "val": "org.springframework.web.bind.annotation.RequestMapping"
}
```

## 说明
本篇由 1.0.0 原项目场景「依赖探测 / Classpath 枚举」全量导入，保证知识条目完整；详细链级跟踪可在后续版本继续深化。

## 来源
- FastJSON 靶场 1.0.0 场景：`dep-detect`
- 默认端点：`/api/parse`
