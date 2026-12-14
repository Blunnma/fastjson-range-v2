# 启动最新版 FastJSON 靶场（2.0.17）

> 当前最新版本：**2.0.17**
> 最新构建产物：`poc-temp/thin-bundle/fastjson-rangefield-2.0.17-thin.jar`（md5 `5cfc0ed2992159edab02672de56dfb86`）

---

## 一、本机启动（Windows，一条命令）

```powershell
cd <PROJECT_ROOT>\poc-temp\thin-deploy
.\run.bat
```

打开 <http://127.0.0.1:7080/range> 即可。

`run.bat` 做的事：

```bat
@echo off
cd /d "%~dp0"
set SERVER_ADDRESS=0.0.0.0
set SERVER_PORT=7080
set LAB_MODE=range
set LAB_RANGE_VERSION=1.2.47
set FASTJSON_RUNTIME_ENABLED=true
set FASTJSON_RUNTIME_PROJECT_DIR=%~dp0
set LAB_STORAGE_ROOT=%~dp0data
"<JDK8_HOME>\bin\java.exe" -cp "fastjson-rangefield-2.0.17-thin.jar;libs\fastjson-1.2.47.jar;libs\commons-io-2.6.jar;libs\mysql-connector-java-5.1.47.jar" org.springframework.boot.loader.PropertiesLauncher
```

**要点**：`cd /d "%~dp0"` 不能省 —— `runtime.projectDir` 默认取当前工作目录，所有版本矩阵、content、poc-temp 都靠它定位。

---

## 二、部署到别的机器（VM / 服务器）

### 2.1 需要拷贝的文件

```
<部署根目录>\
├── fastjson-rangefield-2.0.17-thin.jar      ← 48.2 MB，内核
├── libs\                                    ← 11 个依赖 jar，约 9.3 MB
│   ├── fastjson-1.2.24.jar / 1.2.47 / 1.2.68 / 1.2.80 / 1.2.83
│   ├── commons-io-2.6.jar / 2.8.0.jar
│   └── mysql-connector-java-5.1.40 / 5.1.47 / 6.0.3 / 8.0.19
├── content\                                 ← 知识库
├── application.yml                          ← 外部配置（可选，见 2.2）
└── data\                                    ← 运行时数据（可空）
```

全部在 `fastjson-range-v2\poc-temp\thin-bundle\` 下（`content` 在 `fastjson-range-v2\content`）。

### 2.2 外部配置（推荐）

把 `deploy\v2\windows\application.yml` 复制到部署根目录，改这几处：

```yaml
server:
  port: 7080
  address: 0.0.0.0
runtime:
  projectDir: <LAB_DIR>              # 改成实际部署目录，用正斜杠
  jdks:
    - id: jdk8
      major: 8
      javaHome: <JDK8_HOME>    # 改成实际 JDK8 路径
lab:
  storageRoot: <LAB_DIR>/data
  mode: range
```

> Spring Boot 优先读**工作目录**下的 `application.yml`，覆盖 jar 内置那份，不用重新打包。
> `runtime.jdks` 是列表，写了就整体覆盖内置的，不合并。

### 2.3 启动

```bat
cd /d <LAB_DIR>
java -cp "fastjson-rangefield-2.0.17-thin.jar;libs\fastjson-1.2.47.jar;libs\commons-io-2.6.jar;libs\mysql-connector-java-5.1.47.jar" org.springframework.boot.loader.PropertiesLauncher
```

Linux 用 `:` 分隔 classpath：

```bash
cd /opt/fastjson-lab
java -cp "fastjson-rangefield-2.0.17-thin.jar:libs/fastjson-1.2.47.jar:libs/commons-io-2.6.jar:libs/mysql-connector-java-5.1.47.jar" org.springframework.boot.loader.PropertiesLauncher
```

### 2.4 开机自启 / 掉线自愈

Windows 用计划任务（管理员权限）：

```powershell
$act = New-ScheduledTaskAction -Execute 'powershell.exe' -Argument '-NoProfile -ExecutionPolicy Bypass -File <LAB_DIR>\start-lab.ps1'
$trig = New-ScheduledTaskTrigger -AtStartup
$pr = New-ScheduledTaskPrincipal -UserId 'SYSTEM' -LogonType ServiceAccount -RunLevel Highest
Register-ScheduledTask -TaskName 'FastJSONLab-Start' -Action $act -Trigger $trig -Principal $pr
```

看门狗每 2 分钟探测一次（`deploy\v2\windows\watchdog.ps1`），健康判据是
**响应体 >100 字节且含 `fastjsonLibraryVersion`** —— 只判 HTTP 200 会漏掉「200 空响应」的半死状态。

Linux 用 systemd（见 `deploy/v2/linux/start-lab.sh`）：

```ini
[Service]
ExecStart=/opt/fastjson-lab/start-lab.sh
Restart=always
RestartSec=3
```

---

## 三、验证是否启动成功

```powershell
# 1. 版本信息
Invoke-RestMethod http://127.0.0.1:7080/api/info

# 2. 页面
Invoke-WebRequest http://127.0.0.1:7080/range -UseBasicParsing | Select StatusCode, RawContentLength

# 3. 可切换组合
Invoke-RestMethod http://127.0.0.1:7080/api/runtime/list
```

正常应看到：

```
pid=xxxxx   fastjsonLibraryVersion=1.2.47   commonsIoLibraryVersion=2.6   mysqlLibraryVersion=5.1.47
/range  StatusCode=200  RawContentLength=87275
availableRuntimeCount=120（装了 3 个 JDK）；只有 JDK8 时是 40
```

自动化回归：

```powershell
cd <PROJECT_ROOT>
$env:BASE_URL='http://127.0.0.1:7080'
node tools\full-test.mjs      # 期望 SUMMARY 34/34
node tools\smoke-test.mjs     # 期望 SUMMARY 78/78
```

---

## 四、切换版本（运行中）

```powershell
# 切 fastjson / commons-io / mysql
Invoke-RestMethod http://127.0.0.1:7080/api/runtime/switch -Method Post `
  -ContentType 'application/json' `
  -Body '{"id":"jdk8-fj1283-cio280-mysql8019"}'

# 3~6 秒后确认是否生效
Invoke-RestMethod http://127.0.0.1:7080/api/runtime/status
```

`effective=true` 才表示新组合已真正加载。查可用组合用 `/api/runtime/list` 的
`availableJdks` 与 `availableRuntimeCount`。

---

## 五、常见问题

| 现象 | 原因 | 处理 |
|---|---|---|
| 端口没监听，日志无报错 | 从错误的工作目录启动 | 必须 `cd` 到 jar 所在目录 |
| `/api/info` 报 1.2.76 但选的是 1.2.80 | 上游 `JSON.VERSION` 常量写错 | 看 `fastjsonLibraryVersion`（已修正），`fastjsonVersionConstant` 是原始常量 |
| 切换后进程没了 | 旧版重启脚本用 `& java` 启动，子进程被回收 | 2.0.17 已改 `Start-Process`；确认用的是最新 jar |
| 切 JDK 提示 `target JDK not installed` | yml 里 `javaHome` 路径不对 | 改 `application.yml` 的 `runtime.jdks[].javaHome` |
| 200 但响应体为空 | 进程半死 | 看门狗会 2 分钟内重启；或手动重跑 run.bat |
