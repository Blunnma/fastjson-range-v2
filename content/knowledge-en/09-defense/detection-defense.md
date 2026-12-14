---
id: detection-defense
title: Fastjson Detection and Defense Overview
category: Defense
navLabel: Detection and Defense Overview
navOrder: -2
learnOrder: -2
difficulty: Beginner
affected: "all"
dependencies: 
scenario: 
businessEndpoint: 
businessField: 
summary: Summarizes detection indicators, remediation recommendations, and version upgrade strategies for Fastjson vulnerabilities.
versions: all
---

# Fastjson Detection and Defense Overview

## Detection indicators
- The request body contains an @type field and suspicious class names (TemplatesImpl, JdbcRowSetImpl, BasicDataSource, WrapperConnectionPoolDataSource, etc.)
- Keywords such as $$BCEL$$, HexAsciiSerializedMap, _bytecodes, statementInterceptors, and autoDeserialize appear
- Abnormal outbound DNS/JNDI/LDAP/RMI connections

## Remediation recommendations
- Upgrade to a secure version and enable safeMode
- Configure an autoType whitelist and remove unnecessary dependencies
- Strictly validate JSON input
- Restrict server outbound network access and keep JDBC parameters out of attacker control

## Business impact
- Deserialization RCE usually leads directly to server compromise and requires layered protection with WAF, RASP, and log auditing.
