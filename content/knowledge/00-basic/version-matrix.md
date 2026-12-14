---
id: version-matrix
title: Fastjson 版本与利用链矩阵
category: 基础
navLabel: 版本与利用链矩阵
navOrder: -1
learnOrder: -1
difficulty: 入门
affected: "all"
dependencies: 
scenario: 
businessEndpoint: 
businessField: 
summary: 按版本梳理主要利用链的适用性，便于选择练习环境。
versions: all
---

# Fastjson 版本与利用链矩阵

## 版本矩阵（教学用）
| 版本 | 典型链 |
|---|---|
| <=1.2.24 | TemplatesImpl、autoType 基础 |
| 1.2.25~1.2.47 | JNDI + Class 缓存、BCEL、MyBatis-BCEL、C3P0 |
| 1.2.48~1.2.68 | Commons-IO 读写、部分 JNDI |
| 1.2.68~1.2.80 | AspectJ 读文件、Commons-IO 变体 |
| 1.2.76~1.2.83 | Groovy 类加载 |
| 依赖 mysql 5.1.x | MySQL JDBC 反序列化 |

> 版本矩阵需随实测更新；不同依赖组合会影响可用性。
