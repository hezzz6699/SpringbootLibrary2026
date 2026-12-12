# 停止由 start-local-db.ps1 启动的 MySQL 实例（只停止 3307 端口对应的进程）。
$ErrorActionPreference = 'Stop'
$port = 3307
$conn = Get-NetTCPConnection -State Listen -LocalPort $port -ErrorAction SilentlyContinue
if (-not $conn) {
    Write-Host "端口 $port 没有监听进程。"
    exit 0
}
$pidToStop = $conn.OwningProcess
$process = Get-Process -Id $pidToStop -ErrorAction SilentlyContinue
if ($process -and $process.ProcessName -like 'mysqld*') {
    Stop-Process -Id $pidToStop -Force
    Write-Host "已停止 MySQL（PID $pidToStop）。"
} else {
    Write-Host "端口 $port 被 $($process.ProcessName) 占用，未自动停止。"
}
