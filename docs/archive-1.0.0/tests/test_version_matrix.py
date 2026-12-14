#!/usr/bin/env python3
"""
Run safe compatibility tests for each page-supported Fastjson version.

The script:
- switches <fastjson.version> in pom.xml
- builds and starts the lab with JDK 8
- tests only POCs marked compatible for that version
- writes a markdown report
- restores the original pom.xml content at the end
"""

import json
import os
import re
import subprocess
import sys
import time
import http.client
from pathlib import Path
from urllib.parse import urlparse

import test_page_pocs
import test_page_compat


PROJECT = Path(__file__).resolve().parent
POM = PROJECT / "pom.xml"
REPORT = PROJECT / "version_matrix_test_report.md"
JAVA_HOME = os.environ.get("FASTJSON_JAVA_HOME", r"<JDK8_HOME>")
MAVEN = os.environ.get("FASTJSON_MAVEN", r"<MAVEN_HOME>\bin\mvn.cmd")
BASE_URL = os.environ.get("FASTJSON_RANGE_URL", "http://localhost:7070")
PROXY_URL = os.environ.get("BURP_PROXY", "http://127.0.0.1:8080")
USE_PROXY = os.environ.get("USE_BURP_PROXY", "1") != "0"
VERSIONS = ["1.2.24", "1.2.47", "1.2.68", "1.2.80", "1.2.83"]
REPORTED_VERSION_ALIASES = {
    "1.2.80": {"1.2.80", "1.2.76"},
}


POC_MAP = {name: (endpoint, payload) for name, endpoint, payload in test_page_pocs.POCS}
MANUAL_REQUIRED = {
    "v124-jndi": "requires live LDAP/RMI/JNDI service; dummy localhost LDAP can block",
    "v124-bcel": "real BCEL gadget execution; validate separately with project proof file",
    "v124-templates": "real TemplatesImpl bytecode path; validate separately with project proof file",
    "v147-jndi": "requires live LDAP/RMI/JNDI service; dummy localhost LDAP can block",
    "v147-bcel": "real BCEL gadget execution; validate separately with project proof file",
    "v147-mybatis": "real MyBatis/BCEL chain; validate separately with project proof file",
    "v147-c3p0": "real second-deserialization chain; validate separately with project proof file",
    "v180-groovy": "requires hosted Groovy class/service files for full validation",
    "v180-aspectj": "real AspectJ file-read path; validate separately with controlled file target",
    "waf-unicode": "JdbcRowSetImpl/JNDI style payload; requires live LDAP/RMI/JNDI service",
    "waf-underscore": "JdbcRowSetImpl/JNDI style payload; requires live LDAP/RMI/JNDI service",
    "waf-padding": "JdbcRowSetImpl/JNDI style payload; requires live LDAP/RMI/JNDI service",
    "v168-mysql": "requires fake MySQL service for full JDBC deserialization validation",
}


def run(cmd, timeout=120, check=True):
    print(">", " ".join(cmd) if isinstance(cmd, list) else cmd)
    proc = subprocess.run(
        cmd,
        cwd=str(PROJECT),
        text=True,
        stdout=subprocess.PIPE,
        stderr=subprocess.STDOUT,
        timeout=timeout,
        shell=isinstance(cmd, str),
    )
    if proc.stdout:
        print(proc.stdout[-4000:])
    if check and proc.returncode != 0:
        raise RuntimeError("command failed: " + (cmd if isinstance(cmd, str) else " ".join(cmd)))
    return proc.stdout or ""


def env():
    value = os.environ.copy()
    value["JAVA_HOME"] = JAVA_HOME
    value["Path"] = str(Path(JAVA_HOME) / "bin") + os.pathsep + value.get("Path", "")
    value["USE_BURP_PROXY"] = os.environ.get("USE_BURP_PROXY", "1")
    return value


def set_fastjson_version(version):
    text = POM.read_text(encoding="utf-8")
    text = re.sub(r"<fastjson\.version>[^<]+</fastjson\.version>",
                  f"<fastjson.version>{version}</fastjson.version>", text)
    POM.write_text(text, encoding="utf-8")


def stop_lab():
    ps = r"""
$pids=@();
netstat -ano | Select-String ':7070.*LISTENING' | ForEach-Object {
  if($_ -match '\s+(\d+)\s*$'){ $pids += [int]$matches[1] }
};
Get-CimInstance Win32_Process -Filter "name='java.exe'" | Where-Object {
  $_.CommandLine -like '*maven.multiModuleProjectDirectory=<LEGACY_PROJECT_ROOT>*'
} | ForEach-Object { $pids += [int]$_.ProcessId };
$pids | Sort-Object -Unique | ForEach-Object {
  Stop-Process -Id $_ -Force -ErrorAction SilentlyContinue;
  Write-Host ('stopped ' + $_)
};
"""
    subprocess.run(["powershell", "-NoProfile", "-Command", ps], cwd=str(PROJECT),
                   text=True, stdout=subprocess.PIPE, stderr=subprocess.STDOUT, timeout=30)


def start_lab():
    command = [MAVEN, "spring-boot:run", "-DskipTests"]
    print(">", " ".join(command))
    proc = subprocess.Popen(
        command,
        cwd=str(PROJECT),
        env=env(),
        text=True,
        stdout=subprocess.PIPE,
        stderr=subprocess.STDOUT,
    )
    started = time.time()
    lines = []
    while time.time() - started < 90:
        line = proc.stdout.readline() if proc.stdout else ""
        if line:
            print(line.rstrip())
            lines.append(line)
            if "Started FastjsonApplication" in line:
                return proc
        if proc.poll() is not None:
            raise RuntimeError("lab exited before startup")
    raise RuntimeError("lab startup timed out")


def wait_info(expected_version):
    deadline = time.time() + 30
    last_error = None
    while time.time() < deadline:
        try:
            status, raw = request("GET", "/api/info")
            info = json.loads(raw)
            accepted = REPORTED_VERSION_ALIASES.get(expected_version, {expected_version})
            if status == 200 and info.get("fastjsonVersion") in accepted:
                return info
            last_error = raw
        except Exception as exc:
            last_error = str(exc)
        time.sleep(1)
    raise RuntimeError("service did not report expected version " + expected_version + ": " + str(last_error))


def request(method, path, body=None, timeout=15):
    target = urlparse(BASE_URL)
    proxy = urlparse(PROXY_URL)
    data = body.encode("utf-8") if body is not None else None
    headers = {"Content-Type": "application/json"} if body is not None else {}
    if USE_PROXY:
        conn = http.client.HTTPConnection(proxy.hostname, proxy.port, timeout=timeout)
        url = BASE_URL + path
    else:
        conn = http.client.HTTPConnection(target.hostname, target.port, timeout=timeout)
        url = path
    conn.request(method, url, body=data, headers=headers)
    resp = conn.getresponse()
    raw = resp.read().decode("utf-8", errors="replace")
    conn.close()
    return resp.status, raw


def test_poc(name, endpoint, payload):
    try:
        json.loads(payload)
    except Exception as exc:
        return {
            "name": name,
            "endpoint": endpoint,
            "result": "FAIL",
            "http": "-",
            "detail": "invalid JSON: " + str(exc),
        }
    try:
        status, raw = request("POST", endpoint, payload)
        parsed = json.loads(raw)
        ok = status < 500 and isinstance(parsed, dict) and "success" in parsed
        detail = parsed.get("message") or parsed.get("parsedType") or parsed.get("loadedAs") or "response ok"
        return {
            "name": name,
            "endpoint": endpoint,
            "result": "PASS" if ok else "FAIL",
            "http": "HTTP " + str(status),
            "detail": str(detail),
        }
    except Exception as exc:
        return {
            "name": name,
            "endpoint": endpoint,
            "result": "FAIL",
            "http": "-",
            "detail": str(exc),
        }


def main():
    original_pom = POM.read_text(encoding="utf-8")
    started = time.strftime("%Y-%m-%d %H:%M:%S")
    all_rows = []
    summaries = []
    try:
        print("Java home:", JAVA_HOME)
        print("Maven:", MAVEN)
        run([str(Path(JAVA_HOME) / "bin" / "java.exe"), "-version"], timeout=20, check=False)

        for version in VERSIONS:
            print("\n========== Fastjson", version, "==========")
            stop_lab()
            set_fastjson_version(version)
            run([MAVEN, "-q", "compile"], timeout=180)
            proc = start_lab()
            try:
                info = wait_info(version)
                compatible = [
                    poc for poc in test_page_compat.compatible_for(version)
                    if poc in POC_MAP
                ]
                print("Runtime:", info.get("fastjsonVersion"), info.get("jdkVersion"))
                print("Compatible POCs:", ", ".join(compatible))
                rows = []
                for poc in compatible:
                    endpoint, payload = POC_MAP[poc]
                    if poc in MANUAL_REQUIRED:
                        row = {
                            "name": poc,
                            "endpoint": endpoint,
                            "result": "MANUAL_REQUIRED",
                            "http": "-",
                            "detail": MANUAL_REQUIRED[poc],
                        }
                        rows.append(row)
                        all_rows.append((version, row))
                        print(f"SKIP {poc:24s} {endpoint:24s} {MANUAL_REQUIRED[poc]}", flush=True)
                        continue
                    print("TEST", version, poc, endpoint, flush=True)
                    row = test_poc(poc, endpoint, payload)
                    rows.append(row)
                    all_rows.append((version, row))
                    print(f"{row['result']:4s} {poc:24s} {endpoint:24s} {row['http']}")
                passed = sum(1 for row in rows if row["result"] == "PASS")
                tested = sum(1 for row in rows if row["result"] != "MANUAL_REQUIRED")
                manual = sum(1 for row in rows if row["result"] == "MANUAL_REQUIRED")
                summaries.append((version, info, passed, tested, manual))
            finally:
                subprocess.run(["taskkill", "/T", "/F", "/PID", str(proc.pid)],
                               text=True, stdout=subprocess.PIPE, stderr=subprocess.STDOUT, timeout=30)
                stop_lab()
    finally:
        POM.write_text(original_pom, encoding="utf-8")

    lines = [
        "# Fastjson Version Matrix Test Report\n\n",
        f"- Time: {started}\n",
        f"- Target: `{BASE_URL}`\n",
        f"- Java home: `{JAVA_HOME}`\n",
        f"- Versions: `{', '.join(VERSIONS)}`\n\n",
        "## Summary\n\n",
        "| Fastjson | Runtime JDK | Result |\n",
        "|:---|:---|:---|\n",
    ]
    for version, info, passed, tested, manual in summaries:
        lines.append(f"| `{version}` | `{info.get('jdkVersion')}` | `{passed}/{tested} PASS, {manual} manual` |\n")

    lines.extend([
        "\n## Details\n\n",
        "| Fastjson | POC | Endpoint | Result | HTTP | Detail |\n",
        "|:---|:---|:---|:---|:---|:---|\n",
    ])
    for version, row in all_rows:
        detail = row["detail"].replace("|", "\\|").replace("\n", " ")[:180]
        lines.append(
            f"| `{version}` | `{row['name']}` | `{row['endpoint']}` | {row['result']} | {row['http']} | {detail} |\n"
        )

    REPORT.write_text("".join(lines), encoding="utf-8")
    print("\nReport written:", REPORT)

    failures = [row for _, row in all_rows if row["result"] not in ("PASS", "MANUAL_REQUIRED")]
    if failures:
        raise SystemExit(1)


if __name__ == "__main__":
    main()
