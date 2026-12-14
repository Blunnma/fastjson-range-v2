---
id: templatesimpl-rce
title: TemplatesImpl bytecode execution
category: RCE Chains
navLabel: TemplatesImpl RCE
navOrder: 7
learnOrder: 10
difficulty: Intermediate
affected: "<=1.2.24"
dependencies: JDK comes with it (requires SupportNonPublicField)
scenario: templatesimpl-rce
businessEndpoint: /app/api/profile/save
businessField: prefs
summary: Load malicious bytecode through _bytecodes of TemplatesImpl, and execute static code blocks during newTransformer() to achieve command execution without leaving the network.
versions: <=1.2.24
---

# TemplatesImpl bytecode execution

## Overview
Load the malicious bytecode through _bytecodes of TemplatesImpl, and execute the static code block during newTransformer() to achieve command execution without leaving the network.

> Applicable version: <=1.2.24 Dependency: JDK comes with it (requires SupportNonPublicField)

## Principle
- TemplatesImpl internally uses a custom ClassLoader to define the bytecode classes in _bytecodes;
- Assigning values to private fields _bytecodes/_name/_tfactory requires enabling Feature.SupportNonPublicField;
- The class is instantiated when newTransformer() is called, triggering the static initialization block (command execution).

## Call chain
Click "🔗View call chain" on the upper right to expand it layer by layer: entry → parsing/verification → gadget → sink.

## Trigger conditions
- Fastjson <=1.2.24 (lower versions support by default/easy to open SupportNonPublicField)
- Attacker controllable @type and _bytecodes
- TemplatesImpl of the target JDK can be assigned reflectively

## Reproduction steps
1. Generate malicious bytecode (static block execution command of class)
2. Enable SupportNonPublicField to send /api/templates
3. Verification: command output/beacon/file product

## Payload
```json
{"@type":"com.sun.org.apache.xalan.internal.xsltc.trax.TemplatesImpl",
 "_bytecodes":["<BASE64_BYTECODE>"],"_name":"a","_tfactory":{},"_outputProperties":{}}
```

## Detection and Repair
- Upgrade Fastjson, disable SupportNonPublicField
- Detect _bytecodes keyword
- Limit TemplatesImpl loading

## Business scenario binding
- Business endpoint: `/app/api/profile/save`
- Injection field: `prefs`
- Edit this field in "Business Scenario → Personal Center/Order Query" on the right to reproduce.