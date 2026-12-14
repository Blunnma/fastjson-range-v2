---
id: mybatis-bcel
title: MyBatis + BCEL (1.2.31~1.2.47)
category: AutoType
navLabel: Mybatis+BCEL
navOrder: 10
learnOrder: 13
difficulty: 中级
affected: "1.2.31~1.2.47"
dependencies: mybatis
scenario: mybatis-bcel
businessEndpoint: /app/api/profile/save
businessField: prefs
summary: 先缓存 BCEL ClassLoader 与 UnpooledDataSource，再让 driver 使用 $$BCEL$$，触发加载执行。
versions: 1.2.31~1.2.47
---

# MyBatis + BCEL (1.2.31~1.2.47)

## 概览
先缓存 BCEL ClassLoader 与 UnpooledDataSource，再让 driver 使用 $$BCEL$$，触发加载执行。

> 适用版本：1.2.31~1.2.47　依赖：mybatis

## 原理
- 两步：先缓存类绕过黑名单，再触发 UnpooledDataSource.getConnection
- driver 字符串由 BCEL ClassLoader 解码执行

## 调用链
点击右上「🔗 查看调用链」逐层展开：入口 → 解析/校验 → gadget → sink。

## 触发条件
- 存在 mybatis
- Fastjson 1.2.31~1.2.47

## 复现步骤
1. 第一包缓存类
2. 第二包触发 getConnection
3. 验证

## Payload
```json
[{"@type":"java.lang.Class","val":"com.sun.org.apache.bcel.internal.util.ClassLoader"},{"@type":"java.lang.Class","val":"org.apache.ibatis.datasource.unpooled.UnpooledDataSource"}]
```

## 检测与修复
- 升级 Fastjson
- 检测 $$BCEL$$
- 限制 UnpooledDataSource

## 业务场景绑定
- 业务端点：`/app/api/profile/save`
- 注入字段：`prefs`
- 在右侧「业务场景 → 个人中心/订单查询」中编辑该字段即可复现。
