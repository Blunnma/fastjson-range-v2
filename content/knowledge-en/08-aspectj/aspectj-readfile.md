---
id: aspectj-readfile
title: AspectJ File Read via Error Echo
category: File Read
navLabel: Aspectj file read
navOrder: 25
learnOrder: 42
difficulty: Intermediate
affected: "1.2.68~1.2.80"
dependencies: aspectjtools
scenario: aspectj-readfile
businessEndpoint: /app/api/order/query
businessField: orderParams
summary: Point BasicCompilationUnit's fileName to the target file and leak its contents through a compilation error.
versions: 1.2.68~1.2.80
---

# AspectJ File Read via Error Echo

## Overview
Point BasicCompilationUnit's fileName to the target file and leak its contents through a compilation error.

> Applicable versions: 1.2.68~1.2.80 Dependency: aspectjtools

## Principle
- SourceTypeCollisionException provides the compilation unit context
- BasicCompilationUnit(fileName) reads the file
- The java.lang.Character conversion throws an error that echoes the contents

## Call chain
Click "🔗View call chain" on the upper right to expand it layer by layer: entry → parsing/verification → gadget → sink.

## Trigger conditions
- aspectjtools is present
- fileName and class construction are controllable

## Reproduction steps
1. Cache the exception class
2. Construct BasicCompilationUnit pointing to the file
3. Trigger the Character conversion error to read the contents

## Payload
```json
{"@type":"java.lang.Character","c":{"@type":"org.aspectj.org.eclipse.jdt.internal.core.BasicCompilationUnit","fileName":"/etc/passwd"}}
```

## Detection and Repair
- Upgrade Fastjson
- Detect BasicCompilationUnit/fileName
- Restrict error echo

## Business scenario binding
- Business endpoint: `/app/api/order/query`
- Injection field: `orderParams`
- Edit this field in "Business Scenario → Personal Center/Order Query" on the right to reproduce.
