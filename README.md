# FastJSON 靶场 v2

[English](README.en.md) | 简体中文

最后更新：2026-12-20

![FastJSON 靶场 v2 界面预览](assets/readme/banner.png)

<p align="center">
  <a href="https://github.com/Blunnma/fastjson-range-v2/releases/latest"><img alt="Release: 2.0.17" src="https://img.shields.io/badge/Release-2.0.17-2ea44f" /></a>
  <img alt="Platform: Windows | Linux | Docker" src="https://img.shields.io/badge/Platform-Windows%20%7C%20Linux%20%7C%20Docker-1f6feb" />
  <img alt="Fastjson 1.2.24 to 1.2.83" src="https://img.shields.io/badge/Fastjson-1.2.24%20~%201.2.83-8250df" />
  <img alt="JDK 8 / 11 bundled" src="https://img.shields.io/badge/JDK-8%20%2F%2011%20bundled-fb8500" />
  <a href="LICENSE"><img alt="License: PolyForm Noncommercial 1.0.0" src="https://img.shields.io/badge/License-PolyForm%20Noncommercial%201.0.0-6f42c1" /></a>
</p>

**一个支持在运行时切换 Fastjson / Commons-IO / MySQL Connector / JDK 版本组合的 FastJSON 漏洞复现靶场。**

FastJSON 靶场 v2 是一个面向 FastJSON 反序列化漏洞学习的本地复现环境，把「漏洞知识库」「调用链追踪」「交互式复现」和「版本热切换」放在同一个页面里。

[📦 下载最新版本](https://github.com/Blunnma/fastjson-range-v2/releases/latest) · [⚡ 快速开始](#一键启动推荐) · [📸 界面截图](#界面截图) · [🐛 报告问题](https://github.com/Blunnma/fastjson-range-v2/issues)

## 功能列表

- **漏洞知识库**：30 篇 FastJSON 漏洞文章，覆盖原理、触发条件、复现步骤、Payload、检测与防御，并带学习进度与分类筛选。
- **调用链追踪**：按「入口 → Parser → checkAutoType → gadget → sink」分层展示，节点带参数、版本差异、关键代码和 CFR 反编译源码入口。
- **可交互复现**：内置真实电商站点（商城 / 登录 / 个人中心）；也可在「专家模式」直接把 Payload 发到指定后端端点，并自动判定结果。
- **四维版本矩阵**：Fastjson 1.2.24 / 1.2.47 / 1.2.68 / 1.2.80 / 1.2.83 × Commons-IO 2.6 / 2.8.0 × MySQL Connector 5.1.40 / 5.1.47 / 6.0.3 / 8.0.19 × JDK8 / JDK11，共 **80 种组合**，页面顶部一键切换（约 5–10 秒）。
- **开箱即用**：Windows / Linux 发布包内置 JDK8 和 JDK11，无需安装 Java、Maven 或配置环境变量；另有 Docker 发布包。
- **中英双语界面**：右上角 `EN` / `中文` 一键切换，支持 `?lang=en` / `?lang=zh`，知识库、调用链、专家模式和业务页面同步切换。
- **回放与产物管理**：会话级产物计数与上限提示，支持「清理我的产物」，方便反复练习。
- **轻量部署**：所有依赖与知识库内容随包提供，默认仅监听本机；页面顶部提供 JDK / Fastjson / Commons-IO / MySQL 四个版本维度。

## 界面截图

![主界面：漏洞知识库 + 复现练习](assets/readme/01-home.png)

**顶部版本切换**：当前 POC、运行状态、JDK / Fastjson / Commons-IO / MySQL 选择器与 Range 版本。

![顶部版本切换栏](assets/readme/02-version-switch.png)

**专家模式**：选择发送端点、判定期望，直接发送 Payload 查看解析状态、产物与证据。

![专家模式](assets/readme/03-expert-mode.png)

**英文界面**：右上角切换到英文后的页面效果。

![英文界面](assets/readme/04-en-ui.png)

**标签栏收起状态**：默认只显示一行标签，下方箭头用于展开全部标签。

![标签栏收起状态](assets/readme/05-tabs-collapsed.png)

**标签栏展开状态**：点击箭头后显示全部可用版本标签。

![标签栏展开状态](assets/readme/06-tabs-expanded.png)

**独立商城页面**：`/app/shop` 独立打开的真实电商页面，可用于登录、浏览商品、进入个人中心等业务场景练习。

![独立商城页面](assets/readme/07-mall.png)

## 目录结构

Windows / Linux 发布包（`fastjson-range-2.0.17-win.zip` / `fastjson-range-2.0.17-linux.zip`）：

```
fastjson-range-2.0.17/
├── start-windows.bat        Windows 启动脚本（Windows 包）
├── start-linux.sh           Linux 启动脚本（Linux 包）
├── fastjson-rangefield-2.0.17-thin.jar   程序内核（内含 static/i18n.js 等页面资源）
├── jdk/
│   ├── jdk8/                内置 JDK8
│   └── jdk11/               内置 JDK11
├── libs/                    版本切换依赖 jar
├── content/                 知识库文章与调用链
├── screenshots/             Windows / Linux 启动成功截图
├── assets/readme/           README 界面截图与 banner
├── application.yml
├── data/                    运行数据（自动生成）
├── LICENSE                  PolyForm Noncommercial License 1.0.0
├── README.md               中文说明
├── README.en.md            English readme
├── CHANGELOG.md
└── SECURITY.md
```

Docker 发布包（`fastjson-range-2.0.17-docker.zip`）：

```
fastjson-range-2.0.17-docker/
├── run.sh                   一键构建并启动
├── Dockerfile  docker-compose.yml  entrypoint.sh
├── application-container.yml
├── fastjson-rangefield-2.0.17-thin.jar
├── libs/  content/  screenshots/  assets/readme/
├── LICENSE
├── README.md
└── README.en.md
```

## 一键启动（推荐）

发布包已内置 JDK8 和 JDK11，无需安装 Java、Maven，也无需配置环境变量。

### Windows（cmd）

下载 `fastjson-range-2.0.17-win.zip` 并解压后，打开 cmd 命令行窗口，执行：

```bat
cd /d D:\path\to\fastjson-range-2.0.17
start-windows.bat
```

终端出现 `[URL] http://127.0.0.1:7080/range` 后，用浏览器打开该地址（端口被占用时会自动选择空端口并打印实际地址）。

![Windows 启动成功](screenshots/windows-start-success.png)

### Linux

下载 `fastjson-range-2.0.17-linux.zip` 并解压后，执行：

```bash
cd /path/to/fastjson-range-2.0.17
chmod +x start-linux.sh
./start-linux.sh
```

![Linux 启动成功](screenshots/linux-start-success.png)

### Docker

```bash
cd fastjson-range-2.0.17-docker
bash run.sh
```

发布包自带 `jdk/jdk8/` 和 `jdk/jdk11/` 两个内置运行时，启动器自动使用内置 JDK，页面顶部可直接切换 JDK8 / JDK11，无需设置 `FASTJSON_JAVA8_HOME` / `FASTJSON_JAVA11_HOME`。

## 源码启动（java -jar）

Windows（cmd）：

```bat
mvn -DskipTests clean package
java -jar target\fastjson-rangefield-2.0.17.jar
```

Linux：

```bash
mvn -DskipTests clean package
java -jar target/fastjson-rangefield-2.0.17.jar
```

从源码启动需先设置本机 JDK 路径环境变量：`FASTJSON_JAVA8_HOME`、`FASTJSON_JAVA11_HOME`（`FASTJSON_RUNTIME_PROJECT_DIR` 指向源码根目录）。

## 法律范围

**本项目仅限个人学习等非商业用途使用，如有用户因此项目产生法律问题概不负责。**

本项目采用 **PolyForm Noncommercial License 1.0.0** 授权，完整条款见 [LICENSE](LICENSE)。允许个人学习、学术研究、教学等非商业用途下的使用、复制、修改和非商业再分发，禁止任何形式的商业使用。

- **授权使用**：使用者仅可在自身拥有或已获得明确授权的系统、网络与环境中使用本项目，并应确保使用行为处于授权范围之内。任何未经授权的使用、测试或传播均不被允许。
- **合规要求**：使用者应自行了解并遵守所在国家或地区的法律法规、监管要求及所在组织的规章制度，不得将本项目用于任何违法违规用途。
- **责任边界**：作者仅提供用于个人学习与研究的技术资料，不对使用者的行为及其后果承担任何责任。使用者应自行评估并承担使用本项目产生的全部风险。
- **免责声明**：本项目按“现状”提供，不作任何明示或默示的保证。对于因使用、复制或传播本项目（包括其衍生内容）所导致的任何直接或间接损失、数据损坏、业务中断、法律责任或争议，作者概不负责。

## 致谢

感谢 [FastjsonParty](https://github.com/lemono0/FastJsonParty) 原作者的知识内容和灵感。本项目的知识库内容与复现思路参考了该项目的公开分享，在此一并致谢。
