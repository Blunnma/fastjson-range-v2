---
id: bcel-class-bypass
title: BCEL + Class cache bypass
category: AutoType
navLabel: BCEL+Class bypass
navOrder: 9
learnOrder: 12
difficulty: Intermediate
affected: "1.2.36~1.2.47"
dependencies: tomcat-dbcp
scenario: bcel-class-bypass
businessEndpoint: /app/api/profile/save
businessField: prefs
summary: Use java.lang.Class to cache org.apache.tomcat.dbcp.dbcp2.BasicDataSource, and then use BCEL ClassLoader to load malicious bytecode to implement RCE.
versions: 1.2.36~1.2.47
---

# BCEL + Class cache bypass

## Overview
Use java.lang.Class to cache org.apache.tomcat.dbcp.dbcp2.BasicDataSource, and then use BCEL ClassLoader to load malicious bytecode to implement RCE.

> Applicable version: 1.2.36~1.2.47 Dependency: tomcat-dbcp

## Principle
- java.lang.Class first writes BasicDataSource and BCEL ClassLoader into the mappings cache to bypass the blacklist
- When the driverClassName of BasicDataSource starts with $$BCEL$$, it is decoded and definedClass by BCEL ClassLoader
- Load the driver class during instantiation and trigger the static block

## Call chain
Click "🔗View call chain" on the upper right to expand it layer by layer: entry → parsing/verification → gadget → sink.

## Trigger conditions
- Fastjson 1.2.36~1.2.47
- Tomcat-dbcp (BasicDataSource) exists
- Controllable @type and driverClassName

## Reproduction steps
1. Prepare BCEL encoded malicious classes
2. Send cache + trigger combination package
3. Verify command execution/beacon

## Payload
```json
{"name":{"@type":"java.lang.Class","val":"org.apache.tomcat.dbcp.dbcp2.BasicDataSource"},"x":{"name":{"@type":"java.lang.Class","val":"com.sun.org.apache.bcel.internal.util.ClassLoader"},"y":{"@type":"...BasicDataSource","driverClassName":"$$BCEL$$..."}}}
```

## Detection and Repair
- Upgrade Fastjson
- Detect $$BCEL$$ features
- Remove unnecessary tomcat-dbcp dependency

## Business scenario binding
- Business endpoint: `/app/api/profile/save`
- Injection field: `prefs`
- Edit this field in "Business Scenario → Personal Center/Order Query" on the right to reproduce.