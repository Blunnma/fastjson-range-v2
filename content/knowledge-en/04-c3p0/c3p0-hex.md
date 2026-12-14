---
id: c3p0-hex
title: C3P0 secondary deserialization (HexAsciiSerializedMap)
category: RCE Chains
navLabel: C3P0 secondary deserialization
navOrder: 11
learnOrder: 14
difficulty: Advanced
affected: "<=1.2.47"
dependencies: c3p0 + commons-collections
scenario: c3p0-hex
businessEndpoint: /app/api/profile/save
businessField: prefs
summary: Use HexAsciiSerializedMap of WrapperConnectionPoolDataSource.userOverridesAsString to trigger secondary deserialization (CC chain).
versions: <=1.2.47
---

# C3P0 secondary deserialization (HexAsciiSerializedMap)

## Overview
Use HexAsciiSerializedMap of WrapperConnectionPoolDataSource.userOverridesAsString to trigger secondary deserialization (CC chain).

> Applicable version: <=1.2.47 Dependency: c3p0 + commons-collections

## Principle
- C3P0 deserializes HexAsciiSerializedMap content when parsing userOverridesAsString
- Execute commands during deserialization with the help of commons-collections gadget

## Call chain
Click "🔗View call chain" on the upper right to expand it layer by layer: entry → parsing/verification → gadget → sink.

## Trigger conditions
- Exist c3p0 and commons-collections
- Controllable userOverridesAsString

## Reproduction steps
1. Generate CC chain serialization data and convert it to HexAscii format
2. Send combo package
3. Verification

## Payload
```json
{"a":{"@type":"java.lang.Class","val":"com.mchange.v2.c3p0.WrapperConnectionPoolDataSource"},"b":{"@type":"com.mchange.v2.c3p0.WrapperConnectionPoolDataSource","userOverridesAsString":"HexAsciiSerializedMap:..."}}
```

## Detection and Repair
- Upgrade Fastjson
- Detect HexAsciiSerializedMap
- Upgrade/remove c3p0 old version

## Business scenario binding
- Business endpoint: `/app/api/profile/save`
- Injection field: `prefs`
- Edit this field in "Business Scenario → Personal Center/Order Query" on the right to reproduce.