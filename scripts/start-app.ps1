# 启动已经打包好的 SpringbootLibrary2026（thin jar + target/lib）。
$ErrorActionPreference = 'Stop'
$projectRoot = Split-Path -Parent $PSScriptRoot
$jar = Join-Path $projectRoot 'target\SpringbootLibrary2026.jar'
if (-not (Test-Path $jar)) {
    throw '还没有打包，请先执行：mvn clean package -DskipTests'
}

Write-Host '本机访问：http://localhost:8080'
Get-NetIPAddress -AddressFamily IPv4 |
    Where-Object { $_.IPAddress -notlike '127.*' -and $_.IPAddress -notlike '169.254.*' } |
    ForEach-Object { Write-Host ("局域网访问：http://{0}:8080" -f $_.IPAddress) }
Write-Host '按 Ctrl+C 停止服务。'

Set-Location $projectRoot
& java -jar $jar
