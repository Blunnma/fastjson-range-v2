#!/usr/bin/env python3
"""
Validate UI compatibility rules without launching exploits.

Covers JDK and Fastjson as independent dimensions:
- compatible tabs should be normal
- incompatible tabs should be gray but previewable
- default tab should be a compatible version-specific POC
"""

import json
import os
import time
import urllib.request


BASE_URL = os.environ.get("FASTJSON_RANGE_URL", "http://localhost:7070")
PROXY_URL = os.environ.get("BURP_PROXY", "http://127.0.0.1:8080")
USE_PROXY = os.environ.get("USE_BURP_PROXY", "1") != "0"
PROJECT = os.path.dirname(os.path.abspath(__file__))
REPORT = os.path.join(PROJECT, "page_compat_test_report.md")

POC_ORDER = [
    "detect-autoCloseable", "detect-dnslog", "detect-err", "detect-dnslog-verify",
    "dep-detect", "dep-list",
    "v124-jndi", "v124-bcel", "v124-templates",
    "v147-jndi", "v147-bcel", "v147-mybatis", "v147-c3p0",
    "v160-commons-config-jndi", "v161-commons-config2-jndi", "v167-shiro-jndi", "v136-regex-dos",
    "v168-readfile", "v168-readfile-dns", "v168-write-jdk11", "v168-write-jdk8", "v168-write-jdk8-cio28",
    "v168-lockable-dir", "v168-write-jsp", "v168-mysql",
    "v180-groovy", "v180-aspectj",
    "waf-unicode", "waf-underscore", "waf-padding",
]

RANGES = {
    "detect-dnslog-verify": {"max": "1.2.68"},
    "v124-jndi": {"max": "1.2.24"},
    "v124-bcel": {"max": "1.2.24"},
    "v124-templates": {"max": "1.2.24"},
    "v147-jndi": {"max": "1.2.47"},
    "v147-bcel": {"min": "1.2.36", "max": "1.2.47"},
    "v147-mybatis": {"min": "1.2.31", "max": "1.2.47"},
    "v147-c3p0": {"max": "1.2.47"},
    "v160-commons-config-jndi": {"min": "1.2.60", "max": "1.2.60"},
    "v161-commons-config2-jndi": {"min": "1.2.61", "max": "1.2.61"},
    "v167-shiro-jndi": {"min": "1.2.67", "max": "1.2.67"},
    "v136-regex-dos": {"min": "1.2.36", "max": "1.2.62"},
    "v168-readfile": {"min": "1.2.67", "max": "1.2.68"},
    "v168-readfile-dns": {"min": "1.2.67", "max": "1.2.68"},
    "v168-write-jdk11": {"min": "1.2.57", "max": "1.2.68"},
    "v168-write-jdk8": {"min": "1.2.37", "max": "1.2.68"},
    "v168-write-jdk8-cio28": {"min": "1.2.37", "max": "1.2.68"},
    "v168-lockable-dir": {"min": "1.2.68", "max": "1.2.68"},
    "v168-write-jsp": {"max": "0.0.0"},
    "v168-mysql": {"min": "1.2.47", "max": "1.2.83"},
    "v180-groovy": {"min": "1.2.76", "max": "1.2.83"},
    "v180-aspectj": {"min": "1.2.68", "max": "1.2.80"},
    "waf-underscore": {"min": "1.2.36"},
}

JDK_RANGES = {
    "v168-readfile": {"max": 11},
    "v168-readfile-dns": {"max": 11},
    "v168-write-jdk11": {"min": 11, "max": 11},
    "v168-write-jdk8": {"max": 8},
    "v168-write-jdk8-cio28": {"max": 8},
    "v168-lockable-dir": {"max": 8},
}

VERSIONS_TO_CHECK = ["1.2.24", "1.2.47", "1.2.68", "1.2.80", "1.2.83"]
JDKS_TO_CHECK = ["1.8.0_191", "11.0.2", "17.0.12"]
COMMONS_IO_TO_CHECK = ["2.6", "2.8.0"]
COMMONS_IO_RANGES = {
    "v168-write-jdk8": {"max": "2.8.99"},
    "v168-write-jdk8-cio28": {"min": "2.7", "max": "2.8.99"},
}
HIDDEN_POC_IDS = {"v168-write-jdk8-cio28"}

EXPECTED_CHECKS = [
    ("1.8.0_191", "1.2.68", "v168-write-jdk8", True),
    ("1.8.0_191", "1.2.68", "2.8.0", "v168-write-jdk8", True),
    ("1.8.0_191", "1.2.68", "2.8.0", "v168-write-jdk8-cio28", False),
    ("11.0.2", "1.2.68", "v168-write-jdk11", True),
    ("17.0.12", "1.2.68", "v168-write-jdk11", False),
    ("11.0.2", "1.2.68", "v168-write-jdk8", False),
    ("17.0.12", "1.2.68", "v168-write-jdk8", False),
    ("1.8.0_191", "1.2.80", "v180-groovy", True),
    ("1.8.0_191", "1.2.80", "v180-aspectj", True),
    ("1.8.0_191", "1.2.83", "v180-groovy", True),
    ("1.8.0_191", "1.2.83", "v180-aspectj", False),
    ("1.8.0_191", "1.2.83", "v168-mysql", True),
    ("1.8.0_191", "1.2.80", "v168-write-jdk8", False),
]


def version_tuple(version):
    return tuple(int(part) for part in version.split("."))


def version_matches(version, rule):
    if not rule:
        return True
    current = version_tuple(version)
    if "min" in rule and current < version_tuple(rule["min"]):
        return False
    if "max" in rule and current > version_tuple(rule["max"]):
        return False
    return True


def jdk_major(jdk_version):
    if not jdk_version:
        return None
    parts = str(jdk_version).split(".")
    try:
        if parts[0] == "1":
            return int(parts[1])
        return int(parts[0])
    except (IndexError, ValueError):
        return None


def jdk_matches(jdk_version, rule):
    if not rule:
        return True
    major = jdk_major(jdk_version)
    if major is None:
        return True
    if "min" in rule and major < rule["min"]:
        return False
    if "max" in rule and major > rule["max"]:
        return False
    return True


def is_version_poc(poc_id):
    return poc_id.startswith("v") or poc_id.startswith("waf-")


def compatible_for(version, jdk_version=None, commons_io_version="2.6"):
    return [
        poc_id for poc_id in POC_ORDER
        if poc_id not in HIDDEN_POC_IDS
        and version_matches(version, RANGES.get(poc_id))
        and jdk_matches(jdk_version, JDK_RANGES.get(poc_id))
        and version_matches(commons_io_version, COMMONS_IO_RANGES.get(poc_id))
    ]


def default_for(version, jdk_version=None, commons_io_version="2.6"):
    compatible = compatible_for(version, jdk_version, commons_io_version)
    for poc_id in compatible:
        if is_version_poc(poc_id):
            return poc_id
    return compatible[0]


def build_opener():
    opener = urllib.request.build_opener()
    if USE_PROXY:
        opener.add_handler(urllib.request.ProxyHandler({"http": PROXY_URL, "https": PROXY_URL}))
    return opener


def fetch(path):
    opener = build_opener()
    with opener.open(BASE_URL + path, timeout=12) as response:
        return response.read().decode("utf-8", errors="replace")


def post_json(path, payload):
    opener = build_opener()
    data = json.dumps(payload).encode("utf-8")
    request = urllib.request.Request(
        BASE_URL + path,
        data=data,
        headers={"Content-Type": "application/json"},
        method="POST",
    )
    with opener.open(request, timeout=12) as response:
        return response.read().decode("utf-8", errors="replace")


def main():
    started = time.strftime("%Y-%m-%d %H:%M:%S")
    html = fetch("/")
    info = json.loads(fetch("/api/info"))

    required_snippets = [
        ".tab.incompatible",
        "compat-note",
        "activeId=null",
        "tab.className='tab'",
        "sc.className='scenario'",
        "firstCompatible(true)",
        "if(!active||isHiddenScenario(active)||!active._compat)",
        "runtimeJdkSelect",
        "runtimeFastjsonSelect",
        "runtimeCommonsIoSelect",
        "commonsIoRange",
        "commonsIoOk",
        "commonsIoRangeText",
        "FASTJSON_COMMONS_IO_28_JSP_WRITE_HELLO",
        "write-chain-switch",
        "switchJdk8WriteChain",
        "hiddenFromNav:true",
        "JDK8 写文件链切换",
        "scenarioQuickSelect",
        "quickSwitchScenario",
        "tools-shell",
        "tools-grid",
        "tools-intro",
        "工具中心：发包配置",
        "① 发包配置",
        "④ JSP 字符串格式化",
        "visibleSteps",
        "jdkRangeText",
        "wafAutoEncoderPanel",
        "encodeWafPayload",
        "openWafEncoder",
        "fileStatusPanel",
        "checkFileStatus",
        "/api/tools/file-status",
        "/api/tools/http-check",
        "prepareSafeJspHello",
        "/api/tools/jsp-hello-prepare",
        "openSafeJspLanding",
        "checkSafeJspLanding",
        "FASTJSON_SAFE_JSP_WRITE_HELLO",
        "hidden:true",
        "仅首字节/单字节验证",
        "isHiddenScenario",
        "visibleSteps",
        "读文件(DNSLOG)",
    ]

    failures = []
    file_panel_pos = html.find('id="fileStatusPanel"')
    scenario_pos = html.find('id="scenarioContainer"')
    last_closed_details = html.rfind('</details>', 0, scenario_pos)
    if file_panel_pos >= 0 and scenario_pos >= 0 and last_closed_details < file_panel_pos:
        failures.append('scenarioContainer is still inside fileStatusPanel; POC payload area will be hidden')
    for snippet in required_snippets:
        if snippet not in html:
            failures.append("缺少页面逻辑: " + snippet)

    payload_path = os.path.join(PROJECT, "src", "main", "resources", "static", "payloads", "v168-commons-io-copy-write.json")
    with open(payload_path, "r", encoding="utf-8") as fh:
        write_payload = fh.read()
    if "poc-temp/webroot/jsp-safe/hello.jsp" not in write_payload:
        failures.append("write-file payload is not preloaded to safe JSP path")
    if "FASTJSON_SAFE_JSP_WRITE_HELLO" not in write_payload:
        failures.append("write-file payload is not preloaded with safe JSP marker")
    for dangerous in ("Runtime.getRuntime", "request.getParameter", "Process", "exec("):
        if dangerous in write_payload:
            failures.append("write-file payload contains dangerous JSP token: " + dangerous)
    cio28_payload_path = os.path.join(PROJECT, "src", "main", "resources", "static", "payloads", "v168-commons-io-27-28-copy-write.json")
    with open(cio28_payload_path, "r", encoding="utf-8") as fh:
        cio28_payload = fh.read()
    if "poc-temp/webroot/jsp-safe/hello-commonsio28.jsp" not in cio28_payload:
        failures.append("Commons-IO 2.7-2.8 payload is not preloaded to safe JSP path")
    if "FASTJSON_COMMONS_IO_28_JSP_WRITE_HELLO" not in cio28_payload:
        failures.append("Commons-IO 2.7-2.8 payload is missing safe JSP marker")
    for dangerous in ("Runtime.getRuntime", "request.getParameter", "Process", "exec("):
        if dangerous in cio28_payload:
            failures.append("Commons-IO 2.7-2.8 payload contains dangerous JSP token: " + dangerous)
    party_payload_path = os.path.join(PROJECT, "src", "main", "resources", "static", "payloads", "v168-writefile-jsp-party-adapted.json")
    with open(party_payload_path, "r", encoding="utf-8") as fh:
        party_payload = fh.read()
    if "poc-temp/webroot/jsp-party/party.jsp" not in party_payload:
        failures.append("FastJsonParty adapted payload is not preloaded to Spring Boot JSP path")
    if "FASTJSON_PARTY_JSP_WRITE_OK" not in party_payload or "FASTJSON_PARTY_JSP_PARSE_PROBE" not in party_payload:
        failures.append("FastJsonParty adapted payload is missing JSP marker/probe")
    for dangerous in ("Runtime.getRuntime", "request.getParameter", "Process", "exec("):
        if dangerous in party_payload:
            failures.append("FastJsonParty adapted payload contains dangerous JSP token: " + dangerous)
    test_dir = os.path.join(PROJECT, "poc-temp", "write")
    os.makedirs(test_dir, exist_ok=True)
    test_file = os.path.join(test_dir, "file-status-test.txt")
    with open(test_file, "w", encoding="utf-8") as fh:
        fh.write("FASTJSON_FILE_STATUS_OK\n")
    try:
        file_status = json.loads(post_json("/api/tools/file-status", {"path": "poc-temp/write/file-status-test.txt", "marker": "FASTJSON_FILE_STATUS_OK"}))
        if not file_status.get("success") or not file_status.get("exists") or not file_status.get("markerFound"):
            failures.append("file-status endpoint marker check failed: " + json.dumps(file_status, ensure_ascii=False))
    except Exception as exc:
        failures.append("file-status endpoint request failed: " + str(exc))
    try:
        jsp_prepare = json.loads(post_json("/api/tools/jsp-hello-prepare", {}))
        if not jsp_prepare.get("success"):
            failures.append("jsp-hello-prepare failed: " + json.dumps(jsp_prepare, ensure_ascii=False))
        jsp_body = fetch(jsp_prepare.get("httpPath", "/jsp-safe/hello.jsp"))
        if "FASTJSON_SAFE_JSP_WRITE_HELLO" not in jsp_body:
            failures.append("safe JSP hello world marker not rendered: " + jsp_body[:200])
    except Exception as exc:
        failures.append("safe JSP hello world request failed: " + str(exc))
    rows = []
    for jdk_version in JDKS_TO_CHECK:
        for version in VERSIONS_TO_CHECK:
            for commons_io_version in COMMONS_IO_TO_CHECK:
                compatible = compatible_for(version, jdk_version, commons_io_version)
                incompatible = [poc_id for poc_id in POC_ORDER if poc_id not in HIDDEN_POC_IDS and poc_id not in compatible]
                default = default_for(version, jdk_version, commons_io_version)
                rows.append((jdk_version, version, commons_io_version, default, compatible, incompatible))
            if default not in compatible:
                failures.append("默认 POC 在该组合不可用: " + jdk_version + " / " + version)
            if not is_version_poc(default):
                failures.append("默认 POC 不是版本相关 POC: " + jdk_version + " / " + version + ": " + default)

    for expected_check in EXPECTED_CHECKS:
        if len(expected_check) == 5:
            jdk_version, version, commons_io_version, poc_id, expected = expected_check
        else:
            jdk_version, version, poc_id, expected = expected_check
            commons_io_version = "2.6"
        actual = poc_id in compatible_for(version, jdk_version, commons_io_version)
        if actual != expected:
            failures.append(
                f"标签点亮状态错误: JDK={jdk_version}, Fastjson={version}, Commons-IO={commons_io_version}, POC={poc_id}, expected={expected}, actual={actual}"
            )

    lines = [
        "# 页面兼容性标签测试报告\n\n",
        f"- 测试时间: {started}\n",
        f"- 目标地址: `{BASE_URL}`\n",
        f"- 当前 FastJSON: `{info.get('fastjsonVersion')}`\n",
        f"- FastJSON 内部版本: `{info.get('fastjsonLibraryVersion')}`\n",
        f"- 当前 JDK: `{info.get('jdkVersion')}`\n",
        f"- 测试结果: `{'通过' if not failures else '失败'}`\n\n",
        "| JDK | FastJSON | Commons-IO | 默认 POC | 可用数量 | 灰色预览数量 |\n",
        "|:---|:---|:---|:---|---:|---:|\n",
    ]
    for jdk_version, version, commons_io_version, default, compatible, incompatible in rows:
        lines.append(f"| `{jdk_version}` | `{version}` | `{commons_io_version}` | `{default}` | {len(compatible)} | {len(incompatible)} |\n")

    lines.append("\n## 各组合可用 POC\n\n")
    for jdk_version, version, commons_io_version, default, compatible, _ in rows:
        lines.append(
            f"- JDK `{jdk_version}` / Fastjson `{version}` / Commons-IO `{commons_io_version}` 默认 `{default}`: "
            + ", ".join(f"`{x}`" for x in compatible)
            + "\n"
        )

    if failures:
        lines.append("\n## 失败项\n\n")
        for failure in failures:
            lines.append(f"- {failure}\n")

    with open(REPORT, "w", encoding="utf-8") as fh:
        fh.writelines(lines)

    print(f"当前 FastJSON: {info.get('fastjsonVersion')}")
    print(f"FastJSON 内部版本: {info.get('fastjsonLibraryVersion')}")
    print(f"当前 JDK: {info.get('jdkVersion')}")
    for jdk_version, version, commons_io_version, default, compatible, incompatible in rows:
        print(f"通过 JDK={jdk_version} Fastjson={version} Commons-IO={commons_io_version}: 默认={default}, 可用={len(compatible)}, 灰色={len(incompatible)}")
    print(f"报告已写入: {REPORT}")

    if failures:
        for failure in failures:
            print("失败 " + failure)
        raise SystemExit(1)


if __name__ == "__main__":
    main()
