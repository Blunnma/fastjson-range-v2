# FastJSON 靶场启动器（由计划任务托管，不依赖登录会话）
# 用法：start-lab.ps1 [-Fastjson 1.2.47] [-CommonsIo 2.6] [-Mysql 5.1.47]
param(
  [string]$Fastjson = '1.2.47',
  [string]$CommonsIo = '2.6',
  [string]$Mysql = '5.1.47'
)

$ErrorActionPreference = 'Stop'

# 参数兜底：被计划任务/看门狗以空值调用时回默认，避免拼出 fastjson-.jar
if (-not $Fastjson)  { $Fastjson  = '1.2.47' }
if (-not $CommonsIo) { $CommonsIo = '2.6' }
if (-not $Mysql)     { $Mysql     = '5.1.47' }
foreach ($pair in @(@('Fastjson', $Fastjson), @('CommonsIo', $CommonsIo), @('Mysql', $Mysql))) {
  if ($pair[1] -notmatch '^[0-9]+\.[0-9]+(\.[0-9]+)?$') {
    throw "invalid $($pair[0]) version: '$($pair[1])'"
  }
}

$Lab = '<LAB_DIR>'
$Log = Join-Path $Lab 'out.log'
$ErrLog = Join-Path $Lab 'err.log'

$env:JAVA_HOME = '<JDK8_HOME>'
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
Set-Location $Lab

# 已有实例在监听则直接返回，避免重复启动
$owner = Get-NetTCPConnection -LocalPort 7080 -State Listen -ErrorAction SilentlyContinue |
         Select-Object -First 1 -ExpandProperty OwningProcess
if ($owner) {
  Write-Output "already running pid=$owner"
  exit 0
}

$env:SERVER_ADDRESS = '0.0.0.0'
$env:SERVER_PORT = '7080'
$env:LAB_MODE = 'range'
$env:LAB_RANGE_VERSION = $Fastjson
$env:LAB_BUILD_TIME = (Get-Date -Format 'yyyyMMdd')
$env:FASTJSON_RUNTIME_ENABLED = 'true'
$env:FASTJSON_RUNTIME_PROJECT_DIR = $Lab
$env:LAB_STORAGE_ROOT = Join-Path $Lab 'data'

$cp = @(
  (Join-Path $Lab 'fastjson-rangefield-2.0.16-thin.jar'),
  (Join-Path $Lab "libs\fastjson-$Fastjson.jar"),
  (Join-Path $Lab "libs\commons-io-$CommonsIo.jar"),
  (Join-Path $Lab "libs\mysql-connector-java-$Mysql.jar")
) -join ';'

foreach ($j in $cp.Split(';')) {
  if (-not (Test-Path $j)) { throw "missing jar: $j" }
}

$p = Start-Process -FilePath "$env:JAVA_HOME\bin\java.exe" `
  -ArgumentList @('-cp', $cp, 'org.springframework.boot.loader.PropertiesLauncher') `
  -WorkingDirectory $Lab `
  -RedirectStandardOutput $Log `
  -RedirectStandardError $ErrLog `
  -PassThru -WindowStyle Hidden

$p.Id | Set-Content (Join-Path $Lab 'lab.pid') -Encoding ascii
Write-Output "started pid=$($p.Id) fastjson=$Fastjson cio=$CommonsIo mysql=$Mysql"
