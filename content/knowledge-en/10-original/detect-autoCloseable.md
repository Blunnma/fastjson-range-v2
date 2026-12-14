---
id: detect-autoCloseable
title: Detecting FastJSON Version via AutoCloseable Malformed JSON Error
category: FastJSON Version Detection
navLabel: AutoCloseable version probe
navOrder: 2
learnOrder: 3
difficulty: Beginner
affected: Original scenario
scenario: detect-autoCloseable
businessEndpoint: /api/raw
businessField: prefs
summary: Send @type: java.lang.AutoCloseable and deliberately omit the final }, then determine the exact version from fastjson-version in the Fastjson syntax exception. Note: on 1.2.76+, even 1.2.80 may report 1.2.76.
source: 1.0.0
versions: all
---

# Detecting FastJSON Version via AutoCloseable Malformed JSON Error

## Overview
Send @type: java.lang.AutoCloseable and deliberately omit the final }, then determine the exact version from fastjson-version in the Fastjson syntax exception. Note: on 1.2.76+, even 1.2.80 may report 1.2.76.

## Scenario information
- Applicable: all versions
- Method: malformed JSON error echo

## Reproduction steps
1. Read the principle and scenario information above;
2. Send the payload below in the business scenario on the right or in Expert Mode (/api/raw);
3. Observe the verification panel (business response / artifacts / beacon / command output).

## Payload (Original scenario)
```json
{
  "@type": "java.lang.AutoCloseable"

```

## Notes
This entry is fully imported from the 1.0.0 original project scenario "Detecting FastJSON Version via AutoCloseable Malformed JSON Error" to keep the knowledge entry complete; detailed chain-level tracing can be deepened in later versions.

## Source
- FastJSON Range 1.0.0 scenario: `detect-autoCloseable`
- Default endpoint: `/api/raw`
