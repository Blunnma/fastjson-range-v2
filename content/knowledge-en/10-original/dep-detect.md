---
id: dep-detect
title: Dependency Detection / Classpath Enumeration
category: Dependency Detection (Classpath Enumeration)
navLabel: Dependency Detection
navOrder: 4
learnOrder: 5
difficulty: Beginner
affected: Original scenario
scenario: dep-detect
businessEndpoint: /api/parse
businessField: prefs
summary: Through /api/tools/check-class, load classes without initialization and help generate java.lang.Class Fastjson detection payloads. Supports single-class checks, common dependency tags, and batch enumeration; returns classloader, jar/code location, and package version information. Note: the presence of a class only means part of the environmental conditions are met; it does not mean the vulnerability is necessarily exploitable.
source: 1.0.0
versions: all
---

# Dependency Detection / Classpath Enumeration

## Overview
Through /api/tools/check-class, load classes without initialization and help generate java.lang.Class Fastjson detection payloads. Supports single-class checks, common dependency tags, and batch enumeration; returns classloader, jar/code location, and package version information. Note: the presence of a class only means part of the environmental conditions are met; it does not mean the vulnerability is necessarily exploitable.

## Scenario information
- Detection method: single-class check / batch enumeration of common dependencies
- Criteria: exists=true or parsedType=java.lang.Class

## Reproduction steps
1. Read the principle and scenario information above;
2. Send the payload below in the business scenario on the right or in Expert Mode (/api/parse);
3. Observe the verification panel (business response / artifacts / beacon / command output).

## Payload (Original scenario)
```json
{
  "@type": "java.lang.Class",
  "val": "org.springframework.web.bind.annotation.RequestMapping"
}
```

## Notes
This entry is fully imported from the 1.0.0 original project scenario "Dependency Detection / Classpath Enumeration" to keep the knowledge entry complete; detailed chain-level tracing can be deepened in later versions.

## Source
- FastJSON Range 1.0.0 scenario: `dep-detect`
- Default endpoint: `/api/parse`
