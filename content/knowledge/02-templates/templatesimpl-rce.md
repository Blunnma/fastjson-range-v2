---
id: templatesimpl-rce
title: TemplatesImpl 字节码执行
category: RCE链
navLabel: TemplatesImpl RCE
navOrder: 7
learnOrder: 10
difficulty: 进阶
affected: "<=1.2.24"
dependencies: JDK 自带（需 SupportNonPublicField）
scenario: templatesimpl-rce
businessEndpoint: /app/api/profile/save
businessField: prefs
summary: 通过 TemplatesImpl 的 _bytecodes 加载恶意字节码，在 newTransformer() 时执行静态代码块，实现不出网命令执行。
versions: <=1.2.24
---

# TemplatesImpl 字节码执行

## 概览
通过 TemplatesImpl 的 _bytecodes 加载恶意字节码，在 newTransformer() 时执行静态代码块，实现不出网命令执行。

> 适用版本：<=1.2.24　依赖：JDK 自带（需 SupportNonPublicField）

## 原理
- TemplatesImpl 内部使用自定义 ClassLoader 定义 _bytecodes 中的字节码类；
- 给私有字段 _bytecodes/_name/_tfactory 赋值需要开启 Feature.SupportNonPublicField；
- 调用 newTransformer() 时实例化该类，触发 static 初始化块（命令执行）。

## 调用链
点击右上「🔗 查看调用链」逐层展开：入口 → 解析/校验 → gadget → sink。

## 触发条件
- Fastjson <=1.2.24（低版本默认支持/易开启 SupportNonPublicField）
- 攻击者可控 @type 与 _bytecodes
- 目标 JDK 的 TemplatesImpl 可被反射赋值

## 复现步骤
1. 生成恶意字节码（class 的静态块执行命令）
2. 启用 SupportNonPublicField 发送 /api/templates
3. 验证：命令输出/beacon/文件产物

## Payload
```json
{"@type":"com.sun.org.apache.xalan.internal.xsltc.trax.TemplatesImpl",
 "_bytecodes":["<BASE64_BYTECODE>"],"_name":"a","_tfactory":{},"_outputProperties":{}}
```

## 检测与修复
- 升级 Fastjson，禁用 SupportNonPublicField
- 检测 _bytecodes 关键字
- 限制 TemplatesImpl 加载

## 业务场景绑定
- 业务端点：`/app/api/profile/save`
- 注入字段：`prefs`
- 在右侧「业务场景 → 个人中心/订单查询」中编辑该字段即可复现。
