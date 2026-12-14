# FastJSON Range v2

English | [简体中文](README.md)

**A FastJSON vulnerability reproduction range that supports runtime switching of Fastjson / Commons-IO / MySQL Connector / JDK version combinations.**

Current version: **2.0.17** (2026-12-15)

> Quick start: download and extract the release package, then run `start-windows.bat` in a cmd window in the extracted directory (on Linux, run `./start-linux.sh`). JDK8 and JDK11 are bundled; no Java installation or environment setup is required.

## Purpose

FastJSON Range v2 is a local reproduction environment for learning FastJSON deserialization vulnerabilities, combining a vulnerability knowledge base and an interactive reproduction environment on one page:

- **Knowledge base**: 30 FastJSON vulnerability articles covering principles, trigger conditions, reproduction steps, payloads, detection and defense.
- **Call chain tracing**: a layered view from Entry → Parser → checkAutoType → gadget → sink, with parameters, version differences and key code on each node.
- **Reproduction environment**: an interactive e-commerce site (shop / login / profile); Expert Mode can also send payloads directly to a chosen endpoint.
- **Version switching**: switch Fastjson / Commons-IO / MySQL Connector / JDK across four dimensions at the top of the page; the JVM restarts automatically (about 5–10 s). Fastjson supports 1.2.24, 1.2.47, 1.2.68, 1.2.80, 1.2.83 — JDK 2 × Fastjson 5 × Commons-IO 2 × MySQL 4 = 80 combinations.
- **UI language**: use the `EN` / `中文` button at the top right to switch the interface between Chinese and English (also works with `?lang=en` / `?lang=zh`).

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
├── content/                 knowledge-base articles and call chains
├── screenshots/             Windows / Linux startup success screenshots
├── application.yml
├── data/                    runtime data (auto-generated)
├── LICENSE                  PolyForm Noncommercial License 1.0.0
├── README.md
├── README.en.md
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
├── libs/  content/  screenshots/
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
