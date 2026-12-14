---
id: aspectj-readfile
title: AspectJ 报错回显读文件
category: 文件读取
navLabel: Aspectj 读文件
navOrder: 25
learnOrder: 42
difficulty: 中级
affected: "1.2.68~1.2.80"
dependencies: aspectjtools
scenario: aspectj-readfile
businessEndpoint: /app/api/order/query
businessField: orderParams
summary: 利用 BasicCompilationUnit 的 fileName 指向目标文件，通过编译报错回显文件内容。
versions: 1.2.68~1.2.80
---

# AspectJ 报错回显读文件

## 概览
利用 BasicCompilationUnit 的 fileName 指向目标文件，通过编译报错回显文件内容。

> 适用版本：1.2.68~1.2.80　依赖：aspectjtools

## 原理
- SourceTypeCollisionException 提供编译单元上下文
- BasicCompilationUnit(fileName) 读取文件
- java.lang.Character 转换时抛错带回显

## 调用链
点击右上「🔗 查看调用链」逐层展开：入口 → 解析/校验 → gadget → sink。

## 触发条件
- 存在 aspectjtools
- 可控 fileName 与类构造

## 复现步骤
1. 缓存异常类
2. 构造 BasicCompilationUnit 指向文件
3. 触发 Character 转换报错读内容

## Payload
```json
{"@type":"java.lang.Character","c":{"@type":"org.aspectj.org.eclipse.jdt.internal.core.BasicCompilationUnit","fileName":"/etc/passwd"}}
```

## 检测与修复
- 升级 Fastjson
- 检测 BasicCompilationUnit/fileName
- 限制报错回显

## 业务场景绑定
- 业务端点：`/app/api/order/query`
- 注入字段：`orderParams`
- 在右侧「业务场景 → 个人中心/订单查询」中编辑该字段即可复现。
