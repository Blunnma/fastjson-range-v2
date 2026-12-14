param(
  [string]$ProjectDir = $env:FASTJSON_RUNTIME_PROJECT_DIR,
  [string]$Maven = $env:FASTJSON_RUNTIME_MAVEN,
  [string]$Repo = $env:FASTJSON_RUNTIME_MAVEN_REPO,
  [string]$JavaHome = $env:JAVA_HOME,
  [int]$Port = 7080
)

$ErrorActionPreference = 'Stop'
if ([string]::IsNullOrWhiteSpace($ProjectDir)) { $ProjectDir = (Resolve-Path (Join-Path $PSScriptRoot '..')).Path }
else { $ProjectDir = [System.IO.Path]::GetFullPath($ProjectDir) }

function Resolve-DeployPath {
  param(
    [string]$BaseDir,
    [string]$Value,
    [string]$DefaultRelative
  )
  if ([string]::IsNullOrWhiteSpace($Value)) { $Value = $DefaultRelative }
  if ([System.IO.Path]::IsPathRooted($Value)) { return [System.IO.Path]::GetFullPath($Value) }
  return [System.IO.Path]::GetFullPath((Join-Path $BaseDir $Value))
}

if ([string]::IsNullOrWhiteSpace($Maven)) { $Maven = 'mvn' }
$Repo = Resolve-DeployPath -BaseDir $ProjectDir -Value $Repo -DefaultRelative 'poc-temp\maven-repo'
New-Item -ItemType Directory -Force -Path $Repo | Out-Null

$env:FASTJSON_RUNTIME_PROJECT_DIR = $ProjectDir
$env:FASTJSON_RUNTIME_MAVEN = $Maven
$env:FASTJSON_RUNTIME_MAVEN_REPO = $Repo
$env:SERVER_PORT = "$Port"
if (-not [string]::IsNullOrWhiteSpace($JavaHome)) {
  $env:JAVA_HOME = $JavaHome
  $env:Path = "$env:JAVA_HOME\bin;$env:Path"
}

Write-Host "[fastjson-rangefield] Starting on http://localhost:$Port/"
Write-Host "[fastjson-rangefield] ProjectDir=$ProjectDir"
Write-Host "[fastjson-rangefield] Maven=$Maven"
Write-Host "[fastjson-rangefield] MavenRepo=$Repo"

Push-Location $ProjectDir
try {
  & $Maven "-Dmaven.repo.local=$Repo" spring-boot:run '-DskipTests'
} finally {
  Pop-Location
}
