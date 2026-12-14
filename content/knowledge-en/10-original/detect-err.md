---
id: detect-err
title: Error-based FastJSON Detection (Knowledge Base Error Method)
category: FastJSON Fingerprinting
navLabel: Error-based FastJSON Probe
navOrder: 1
learnOrder: 2
difficulty: Beginner
affected: Original scenario
scenario: detect-err
businessEndpoint: /api/login
businessField: prefs
summary: "Following the knowledge base entry \"Fingerprinting Fastjson / Error-based Exploitation\": send probes with an unclosed brace, misaligned double quotes, or @type, and determine whether the backend parses with Fastjson from JSONException / syntax error / illegal identifier in the response."
source: 1.0.0
versions: all
---

# Error-based FastJSON Detection (Knowledge Base Error Method)

## Overview
Following the knowledge base entry "Fingerprinting Fastjson / Error-based Exploitation": send probes with an unclosed brace, misaligned double quotes, or @type, and determine whether the backend parses with Fastjson from JSONException / syntax error / illegal identifier in the response.

## Scenario information
- Source: Fastjson full-version detection and exploitation PoC.md / Error-based exploitation
- Method: Exception echo
- Default endpoint: /api/login

## Reproduction steps
1. Read the principle and scenario information above;
2. Send the payload below in the business scenario on the right or in Expert Mode (/api/login);
3. Observe the verification panel (business response / artifacts / beacon / command output).

## Payload (Original scenario)
```json
{"name":"hello", "age":2
```

## Notes
This entry was fully imported from the 1.0.0 original project scenario "Error-based FastJSON Detection (Knowledge Base Error Method)" to keep the knowledge entry complete; detailed chain-level tracking may be expanded in later versions.

## Source
- FastJSON Range 1.0.0 scenario: `detect-err`
- Default endpoint: `/api/login`
