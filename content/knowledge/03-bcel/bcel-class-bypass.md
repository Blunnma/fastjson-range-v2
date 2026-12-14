---
id: bcel-class-bypass
title: BCEL + Class 缓存绕过
category: AutoType
navLabel: BCEL+Class绕过
navOrder: 9
learnOrder: 12
difficulty: 进阶
affected: "1.2.36~1.2.47"
dependencies: tomcat-dbcp
scenario: bcel-class-bypass
businessEndpoint: /app/api/profile/save
businessField: prefs
summary: 利用 java.lang.Class 缓存 org.apache.tomcat.dbcp.dbcp2.BasicDataSource，再用 BCEL ClassLoader 加载恶意字节码实现 RCE。
versions: 1.2.36~1.2.47
---

# BCEL + Class 缓存绕过

## 概览
利用 java.lang.Class 缓存 org.apache.tomcat.dbcp.dbcp2.BasicDataSource，再用 BCEL ClassLoader 加载恶意字节码实现 RCE。

> 适用版本：1.2.36~1.2.47　依赖：tomcat-dbcp

## 原理
- java.lang.Class 先把 BasicDataSource 与 BCEL ClassLoader 写入 mappings 缓存，绕过黑名单
- BasicDataSource 的 driverClassName 以 $$BCEL$$ 开头时，由 BCEL ClassLoader 解码并 defineClass
- 实例化时加载驱动类，触发静态块

## 调用链
点击右上「🔗 查看调用链」逐层展开：入口 → 解析/校验 → gadget → sink。

## 触发条件
- Fastjson 1.2.36~1.2.47
- 存在 tomcat-dbcp（BasicDataSource）
- 可控 @type 与 driverClassName

## 复现步骤
1. 准备 BCEL 编码的恶意类
2. 发送缓存 + 触发组合包
3. 验证命令执行/beacon

## Payload
```json
{"name":{"@type":"java.lang.Class","val":"org.apache.tomcat.dbcp.dbcp2.BasicDataSource"},"x":{"name":{"@type":"java.lang.Class","val":"com.sun.org.apache.bcel.internal.util.ClassLoader"},"y":{"@type":"...BasicDataSource","driverClassName":"$$BCEL$$..."}}}
```

## 检测与修复
- 升级 Fastjson
- 检测 $$BCEL$$ 特征
- 移除不必要的 tomcat-dbcp 依赖

## 业务场景绑定
- 业务端点：`/app/api/profile/save`
- 注入字段：`prefs`
- 在右侧「业务场景 → 个人中心/订单查询」中编辑该字段即可复现。
