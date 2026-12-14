# FastJSON Real Test Plan

## Confirm-Before-Run Rule

Every test below requires explicit confirmation before execution. The test runner must state:

- FastJSON version or lab scenario
- Vulnerability category
- Target endpoint
- Burp Collaborator or loopback target
- Temporary read/write path, if any
- Expected success signal
- Cleanup action

## Safety Boundary

- Allowed read path: `<LEGACY_PROJECT_ROOT>\poc-temp\read\proof.txt`
- Allowed write directory: `<LEGACY_PROJECT_ROOT>\poc-temp\write`
- Forbidden paths: system directories, startup directories, user documents, browser data, source files, project build files, web roots outside the dedicated lab
- No destructive commands
- No persistence
- No real webshell outside the dedicated temporary/lab path
- No command execution beyond harmless proof commands or Burp Collaborator callbacks
- Burp proxy: `127.0.0.1:8080`

## Knowledge Source

Docker files in the knowledge directory are reference material only. They will not be started or used as the test target.

- `<TOOL_DIR>\FastJsonParty-main\README.md`
- `<TOOL_DIR>\FastJsonParty-main\Fastjson全版本检测及利用-Poc.md`
- `<TOOL_DIR>\FastJsonParty-main\FastJson1268写文件RCE探究.md`
- Scenario write-ups under:
  - `1245-jdk8u342`
  - `1247-jndi`
  - `1247-jndi-waf`
  - `1247-waf-c3p0`
  - `1268-readfile`
  - `1268-jkd11-writefile`
  - `1268-jdk8-writefile`
  - `1268-writefile-jsp`
  - `1268-writefile-no-network`
  - `1268-jdbc`
  - `1280-groovy`
  - `1283-serialize`

## Proposed Order

1. Self-built lab baseline confirmation
   - Goal: confirm our `fastjson-rangefield` app is running, then confirm FastJSON version, JDK version, and classpath gadgets through `/api/info`.
   - Risk: none.

2. FastJSON version switch checkpoint
   - Goal: switch or confirm one FastJSON version at a time in our self-built lab.
   - Rule: ask for confirmation before each version.

3. Burp Collaborator DNS callback
   - Goal: verify outbound DNS behavior from the self-built lab without code execution.
   - Requires: user-provided Collaborator domain.

4. FastJSON 1.2.47 JNDI/mappings cache test
   - Goal: verify callback or expected JDK/runtime block.
   - Constraint: no command execution unless separately confirmed.

5. FastJSON 1.2.47 WAF bypass variants
   - Goal: verify Unicode, underscore/dash, and padding parsing behavior.
   - Constraint: callback-only or blocked-response-only.

6. FastJSON 1.2.47 C3P0 second deserialization
   - Goal: verify chain reachability.
   - Constraint: no memory shell; only harmless marker/callback payload if separately confirmed.

7. FastJSON 1.2.68 file read
   - Goal: read only `<LEGACY_PROJECT_ROOT>\poc-temp\read\proof.txt`.
   - Constraint: no system file reads.

8. FastJSON 1.2.68 file write
   - Goal: write only under `<LEGACY_PROJECT_ROOT>\poc-temp\write`.
   - Constraint: no JSP/webroot/system path unless the target is a dedicated disposable lab container and separately confirmed.

9. FastJSON 1.2.68 JDBC deserialization
   - Goal: verify fake MySQL/JDBC callback behavior.
   - Constraint: callback-only unless separately confirmed.

10. FastJSON 1.2.80 Groovy/AspectJ
    - Goal: verify dependency and runtime reachability.
    - Constraint: no command execution unless separately confirmed.

11. FastJSON 1.2.83 native serialization
    - Goal: verify native serialization scenario separately.
    - Constraint: no destructive payloads.
