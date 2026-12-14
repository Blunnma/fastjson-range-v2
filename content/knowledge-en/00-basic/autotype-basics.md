---
id: autotype-basics
title: Fastjson AutoType basics and deserialization principles
category: Basics
navLabel: AutoType basics
navOrder: 90
learnOrder: 1
difficulty: Beginner
affected: all
scenario: jndi-class-bypass
versions: all
---

# Fastjson AutoType basics and deserialization principles

## Overview
When Fastjson deserializes, if the `@type` field exists in JSON, it will try to instantiate the object according to this class and call the setter. When inputs are controllable, data can become code for execution. This article explains the working mechanism of autoType and lays the foundation for subsequent utilization chains.

## Background and Principle
- `JSON.parseObject(text)` Parse `@type` (when autoType is turned on or whitelist/cache is hit).
- `checkAutoType(className)` Decide whether to allow loading of this class: allowed by default in the early stage, and blacklist will be introduced later; relaxed in `autoTypeSupport=true`.
- Once a class is loaded and processed by `JavaBeanDeserializer`, it will be assigned via setter/getter, potentially triggering dangerous side effects.

## Trigger conditions
- The target uses Fastjson, and there are controllable `@type` deserialization points;
- Version/switch meets chain requirements; dependent classes are on classpath.

## Reproduction steps
1. Select "Personal Center" in the business scenario on the right, edit prefs JSON or switch to expert mode;
2. Use the call chain of the article "JNDI + Class Cache Bypass" to understand each step;
3. Observe the product/beacon/command output of the verification panel after sending.

## Detection and Repair
Upgrade Fastjson to a safe version; enable safeMode; configure autoType whitelist; audit whether the `JSON.parse` input is controllable.