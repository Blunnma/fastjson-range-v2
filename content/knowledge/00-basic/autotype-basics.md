---
id: autotype-basics
title: Fastjson AutoType 基础与反序列化原理
category: 基础
navLabel: AutoType 基础
navOrder: 90
learnOrder: 1
difficulty: 入门
affected: all
scenario: jndi-class-bypass
versions: all
---

# Fastjson AutoType 基础与反序列化原理

## 概览
Fastjson 反序列化时若 JSON 中存在 `@type` 字段，会尝试按该类实例化对象并调用 setter。当输入可控时，数据就可能变成代码执行。本篇讲清 autoType 的工作机制，为后续利用链打基础。

## 背景与原理
- `JSON.parseObject(text)` 解析 `@type`（开启 autoType 或命中白名单/缓存时）。
- `checkAutoType(className)` 决定是否允许加载该类：早期默认允许，后续引入黑名单；`autoTypeSupport=true` 时放宽。
- 一旦类被加载并被 `JavaBeanDeserializer` 处理，会通过 setter/getter 赋值，可能触发危险副作用。

## 触发条件
- 目标使用 Fastjson，存在可控的 `@type` 反序列化点；
- 版本/开关满足链要求；依赖类在 classpath 中。

## 复现步骤
1. 在右侧业务场景中选择「个人中心」，编辑 prefs JSON 或切专家模式；
2. 使用文章《JNDI + Class 缓存绕过》的调用链理解每一步；
3. 发送后观察验证面板的产物 / beacon / 命令输出。

## 检测与修复
升级 Fastjson 至安全版本；开启 safeMode；配置 autoType 白名单；审计 `JSON.parse` 输入是否可控。
