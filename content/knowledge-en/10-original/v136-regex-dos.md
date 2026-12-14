---
id: v136-regex-dos
title: Regex JSONPath Denial-of-Service Probe (1.2.36~1.2.62)
category: FastJSON 1.2.60~1.2.67 Specific Chains
navLabel: 1.2.36~1.2.62 DoS
navOrder: 15
learnOrder: 23
difficulty: Beginner
affected: Original scenario
scenario: v136-regex-dos
businessEndpoint: /api/parse
businessField: prefs
summary: "Denial-of-service payload used in the documentation for black-box version detection. This type of test may consume CPU; the range only performs controlled short-timeout verification, not long-running stress tests."
source: 1.0.0
versions: 1.2.36~1.2.62
---

# Regex JSONPath Denial-of-Service Probe (1.2.36~1.2.62)

## Overview
Denial-of-service payload used in the documentation for black-box version detection. This type of test may consume CPU; the range only performs controlled short-timeout verification, not long-running stress tests.

## Scenario information
- Version: 1.2.36~1.2.62
- Conditions: No additional dependencies
- Risk: DoS

## Reproduction steps
1. Read the principle and scenario information above;
2. Send the payload below in the business scenario on the right or in Expert Mode (/api/parse);
3. Observe the verification panel (business response / artifacts / beacon / command output).

## Payload (Original scenario)
```json
{}
```

## Notes
This entry was fully imported from the 1.0.0 original project scenario "Regex JSONPath Denial-of-Service Probe (1.2.36~1.2.62)" to keep the knowledge entry complete; detailed chain-level tracking may be expanded in later versions.

## Source
- FastJSON Range 1.0.0 scenario: `v136-regex-dos`
- Default endpoint: `/api/parse`
