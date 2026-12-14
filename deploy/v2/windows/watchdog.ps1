# FastJSON 靶场看门狗：探测 7080，无响应则拉起。
# 由计划任务每 2 分钟触发（SYSTEM 身份，不依赖登录）。
$ErrorActionPreference = 'Continue'
$Lab = '<LAB_DIR>'
$WatchLog = Join-Path $Lab 'watchdog.log'

function Write-WatchLog($msg) {
  "$(Get-Date -Format 'yyyy-MM-dd HH:mm:ss')  $msg" | Add-Content $WatchLog -Encoding utf8
}

# 端口有监听且「响应体有效」才算健康。
# 注意：不能只看 HTTP 200 —— 实测出现过 200 但 Content-Length: 0 的半死状态，
# 那时所有端点都返回空体，服务实际不可用。必须校验响应内容。
$healthy = $false
$owner = Get-NetTCPConnection -LocalPort 7080 -State Listen -ErrorAction SilentlyContinue |
         Select-Object -First 1 -ExpandProperty OwningProcess
if ($owner) {
  try {
    $r = Invoke-WebRequest 'http://127.0.0.1:7080/api/info' -UseBasicParsing -TimeoutSec 8
    if ($r.StatusCode -eq 200 -and $r.RawContentLength -gt 100) {
      $body = [string]$r.Content
      if ($body -match '"fastjsonLibraryVersion"') { $healthy = $true }
    }
  } catch { }
}

if ($healthy) { exit 0 }

Write-WatchLog "unhealthy (pid=$owner) -> restarting"

# 清理残留 java 进程（只清本靶场的 PropertiesLauncher）
Get-CimInstance Win32_Process -Filter "Name='java.exe'" -ErrorAction SilentlyContinue |
  Where-Object { $_.CommandLine -like '*PropertiesLauncher*' } |
  ForEach-Object {
    Write-WatchLog "kill stale pid=$($_.ProcessId)"
    Stop-Process -Id $_.ProcessId -Force -ErrorAction SilentlyContinue
  }

Start-Sleep -Seconds 1

# 读取上次切换目标，保持版本一致
$fj = '1.2.47'; $cio = '2.6'; $my = '5.1.47'
$sw = Join-Path $Lab 'poc-temp\runtime-switch\target-version.txt'
if (Test-Path $sw) {
  $spec = (Get-Content $sw -Raw).Trim()
  if ($spec -like 'thin|*') {
    $parts = $spec.Split('|')
    # 逐个剥离前缀与 .jar 后缀（不要链式 -replace，会把版本号清空）
    $fj  = $parts[1]; $fj  = $fj  -replace '^fastjson-', '';              $fj  = $fj  -replace '\.jar$', ''
    $cio = $parts[2]; $cio = $cio -replace '^commons-io-', '';            $cio = $cio -replace '\.jar$', ''
    $my  = $parts[3]; $my  = $my  -replace '^mysql-connector-java-', '';  $my  = $my  -replace '\.jar$', ''
  }
}

# 兜底校验：解析结果必须是合法版本号，否则回默认
if ($fj  -notmatch '^[0-9]+\.[0-9]+(\.[0-9]+)?$') { $fj  = '1.2.47' }
if ($cio -notmatch '^[0-9]+\.[0-9]+(\.[0-9]+)?$') { $cio = '2.6' }
if ($my  -notmatch '^[0-9]+\.[0-9]+(\.[0-9]+)?$') { $my  = '5.1.47' }

try {
  $out = & (Join-Path $Lab 'start-lab.ps1') -Fastjson $fj -CommonsIo $cio -Mysql $my 2>&1
  Write-WatchLog "start-lab: $out"
} catch {
  Write-WatchLog "start-lab FAILED: $($_.Exception.Message)"
}
