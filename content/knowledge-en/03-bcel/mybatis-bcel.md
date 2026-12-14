---
id: mybatis-bcel
title: MyBatis + BCEL (1.2.31~1.2.47)
category: AutoType
navLabel: Mybatis+BCEL
navOrder: 10
learnOrder: 13
difficulty: Intermediate
affected: "1.2.31~1.2.47"
dependencies: mybatis
scenario: mybatis-bcel
businessEndpoint: /app/api/profile/save
businessField: prefs
summary: First cache BCEL ClassLoader and UnpooledDataSource, and then let the driver use $$BCEL$$ to trigger loading execution.
versions: 1.2.31~1.2.47
---

# MyBatis + BCEL (1.2.31~1.2.47)

## Overview
First cache BCEL ClassLoader and UnpooledDataSource, and then let the driver use $$BCEL$$ to trigger loading execution.

> Applicable versions: 1.2.31~1.2.47 Dependency: mybatis

## Principle
- Two steps: first cache the class to bypass the blacklist, and then trigger UnpooledDataSource.getConnection
- The driver string is decoded and executed by BCEL ClassLoader

## Call chain
Click "🔗View call chain" on the upper right to expand it layer by layer: entry → parsing/verification → gadget → sink.

## Trigger conditions
- Existence mybatis
- Fastjson 1.2.31~1.2.47

## Reproduction steps
1. The first package cache class
2. The second package triggers getConnection
3. Verification

## Payload
```json
[{"@type":"java.lang.Class","val":"com.sun.org.apache.bcel.internal.util.ClassLoader"},{"@type":"java.lang.Class","val":"org.apache.ibatis.datasource.unpooled.UnpooledDataSource"}]
```

## Detection and Repair
- Upgrade Fastjson
- Detect $$BCEL$$
- Limit UnpooledDataSource

## Business scenario binding
- Business endpoint: `/app/api/profile/save`
- Injection field: `prefs`
- Edit this field in "Business Scenario → Personal Center/Order Query" on the right to reproduce.