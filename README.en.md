# FastJSON Range v2

English | [简体中文](README.md)

Last updated: 2026-12-21

![FastJSON Range v2 interface preview](assets/readme/banner.png)

<p align="center">
  <a href="https://github.com/Blunnma/fastjson-range-v2/releases/latest"><img alt="Release: 2.0.17" src="https://img.shields.io/badge/Release-2.0.17-2ea44f" /></a>
  <img alt="Platform: Windows | Linux | Docker" src="https://img.shields.io/badge/Platform-Windows%20%7C%20Linux%20%7C%20Docker-1f6feb" />
  <img alt="Fastjson 1.2.24 to 1.2.83" src="https://img.shields.io/badge/Fastjson-1.2.24%20~%201.2.83-8250df" />
  <img alt="JDK 8 / 11 bundled" src="https://img.shields.io/badge/JDK-8%20%2F%2011%20bundled-fb8500" />
  <a href="LICENSE"><img alt="License: PolyForm Noncommercial 1.0.0" src="https://img.shields.io/badge/License-PolyForm%20Noncommercial%201.0.0-6f42c1" /></a>
</p>

**A FastJSON vulnerability reproduction range that supports runtime switching of Fastjson / Commons-IO / MySQL Connector / JDK version combinations.**

FastJSON Range v2 is a local reproduction environment for learning FastJSON deserialization vulnerabilities, combining a vulnerability knowledge base, call-chain tracing, interactive reproduction and live version switching on one page.

[📦 Download latest release](https://github.com/Blunnma/fastjson-range-v2/releases/latest) · [⚡ Quick start](#quick-start-recommended) · [📸 Screenshots](#screenshots) · [🐛 Report an issue](https://github.com/Blunnma/fastjson-range-v2/issues)

## Features

- **Vulnerability knowledge base**: 30 FastJSON vulnerability articles covering principles, trigger conditions, reproduction steps, payloads, detection and defense, with learning progress and category filtering.
- **Call-chain tracing**: a layered view from Entry → Parser → checkAutoType → gadget → sink, with parameters, version differences, key code and a CFR-decompiled source entry on each node.
- **Interactive reproduction**: a built-in real e-commerce site (shop / login / profile); Expert Mode can also send payloads directly to a chosen backend endpoint and automatically judge the result.
- **Four-dimension version matrix**: Fastjson 1.2.24 / 1.2.47 / 1.2.68 / 1.2.80 / 1.2.83 × Commons-IO 2.6 / 2.8.0 × MySQL Connector 5.1.40 / 5.1.47 / 6.0.3 / 8.0.19 × JDK8 / JDK11 — **80 combinations**, switchable from the top of the page (about 5–10 s).
- **Ready out of the box**: Windows / Linux packages bundle JDK8 and JDK11; no Java, Maven or environment variables are needed. A Docker package is also available.
- **Bilingual UI and knowledge base**: the `EN` / `中文` button at the top right switches the interface and the knowledge content between Chinese and English; `?lang=en` / `?lang=zh` is also supported.
- **Replay artifact management**: session-level artifact counters and quota hints, plus "Clean my artifacts" for repeated practice.
- **Lightweight deployment**: dependencies and knowledge content ship with the packages, and the service listens on localhost by default. The top bar exposes JDK / Fastjson / Commons-IO / MySQL version selectors.

## Screenshots

![Main UI: vulnerability knowledge base + replay lab](assets/readme/01-home.png)

**Top version switch**: current POC, runtime status, JDK / Fastjson / Commons-IO / MySQL selectors and the Range version.

![Top version switch bar](assets/readme/02-version-switch.png)

**Expert Mode**: choose a send endpoint and expected verdict, then send a payload directly and inspect parse status, artifacts and evidence.

![Expert Mode](assets/readme/03-expert-mode.png)

**English UI**: the page after switching to English from the top-right button.

![English UI](assets/readme/04-en-ui.png)

**Tab bar — collapsed state**: only one row of tabs is visible by default; the arrow below expands all tabs.

![Tab bar collapsed state](assets/readme/05-tabs-collapsed.png)

**Tab bar — expanded state**: all available version tabs are shown after clicking the arrow.

![Tab bar expanded state](assets/readme/06-tabs-expanded.png)

**Standalone shop page**: the real e-commerce page at `/app/shop`, usable for login, browsing products and entering the profile area.

![Standalone shop page](assets/readme/07-mall.png)

## Directory Structure

Windows / Linux release package (`fastjson-range-2.0.17-win.zip` / `fastjson-range-2.0.17-linux.zip`):

```
fastjson-range-2.0.17/
├── start-windows.bat        Windows launcher (Windows package)
├── start-linux.sh           Linux launcher (Linux package)
├── fastjson-rangefield-2.0.17-thin.jar   program kernel (contains static/i18n.js and other page resources)
├── jdk/
│   ├── jdk8/                bundled JDK8
│   └── jdk11/               bundled JDK11
├── libs/                    version-switching dependency jars
├── content/                 knowledge-base articles and call chains (Chinese + English)
├── screenshots/             Windows / Linux startup success screenshots
├── assets/readme/           README banner and interface screenshots
├── application.yml
├── data/                    runtime data (auto-generated)
├── LICENSE                  PolyForm Noncommercial License 1.0.0
├── README.md                Chinese readme
├── README.en.md             English readme
├── CHANGELOG.md
└── SECURITY.md
```

Docker release package (`fastjson-range-2.0.17-docker.zip`):

```
fastjson-range-2.0.17-docker/
├── run.sh                   one-command build and start
├── Dockerfile  docker-compose.yml  entrypoint.sh
├── application-container.yml
├── fastjson-rangefield-2.0.17-thin.jar
├── libs/  content/  screenshots/  assets/readme/
├── LICENSE
├── README.md
└── README.en.md
```

## Quick Start (Recommended)

The release package includes JDK8 and JDK11 — no Java, Maven or environment variables are needed.

### Windows (cmd)

Download `fastjson-range-2.0.17-win.zip`, extract it, open a cmd window in the extracted directory, then run:

```bat
cd /d D:\path\to\fastjson-range-2.0.17
start-windows.bat
```

When the terminal shows `[URL] http://127.0.0.1:7080/range`, open that address in a browser (if the port is in use, the launcher picks a free port and prints the actual address).

![Windows startup success](screenshots/windows-start-success.png)

### Linux

Download `fastjson-range-2.0.17-linux.zip`, extract it, then run:

```bash
cd /path/to/fastjson-range-2.0.17
chmod +x start-linux.sh
./start-linux.sh
```

![Linux startup success](screenshots/linux-start-success.png)

### Docker

```bash
cd fastjson-range-2.0.17-docker
bash run.sh
```

The package includes two bundled runtimes, `jdk/jdk8/` and `jdk/jdk11/`. The launcher uses the bundled JDK automatically, and the top of the page can switch JDK8 / JDK11 directly — no `FASTJSON_JAVA8_HOME` / `FASTJSON_JAVA11_HOME` setup needed.

## Source Start (java -jar)

Windows (cmd):

```bat
mvn -DskipTests clean package
java -jar target\fastjson-rangefield-2.0.17.jar
```

Linux:

```bash
mvn -DskipTests clean package
java -jar target/fastjson-rangefield-2.0.17.jar
```

When starting from source, first set the local JDK path environment variables: `FASTJSON_JAVA8_HOME`, `FASTJSON_JAVA11_HOME` (`FASTJSON_RUNTIME_PROJECT_DIR` points to the source root).

## Legal Scope

**This project is for personal study and other non-commercial use only. The author accepts no responsibility for any legal issues arising from use of this project.**

This project is licensed under the **PolyForm Noncommercial License 1.0.0**; see [LICENSE](LICENSE) for the full terms. Personal study, academic research and teaching use — use, copy, modify and non-commercial redistribution — are permitted for non-commercial purposes only; any commercial use is prohibited.

- **Authorized use**: Users may use this project only on systems, networks and environments they own or are explicitly authorized to use, and must keep such use within the scope of that authorization. Any unauthorized use, testing or distribution is prohibited.
- **Compliance**: Users are responsible for knowing and complying with the laws, regulations and organizational rules applicable in their jurisdiction, and must not use this project for any unlawful purpose.
- **Liability boundary**: The author provides technical material for personal study and research only, and accepts no responsibility for users' actions or their consequences. Users assume all risks of using this project.
- **Disclaimer**: This project is provided “as is”, without any express or implied warranty. The author is not liable for any direct or indirect loss, data damage, business interruption, legal liability or dispute arising from use, copying or distribution of this project (including derivatives).

## Acknowledgements

Thanks to the original author of [FastjsonParty](https://github.com/lemono0/FastJsonParty) for the knowledge and inspiration. This project's knowledge-base content and reproduction ideas refer to that project's public sharing.
