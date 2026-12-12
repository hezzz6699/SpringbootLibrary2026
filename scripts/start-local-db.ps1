# 启动项目专用的 MySQL 8.4 实例（端口 3307），不会影响系统中已有的 3306 MySQL 服务。
# 使用前请确认 D:\java\mysql\bin\mysqld.exe 存在；如安装路径不同，修改 $MysqlBase。
param(
    [string]$MysqlBase = 'D:\java\mysql',
    [int]$Port = 3307
)

$ErrorActionPreference = 'Stop'
$projectRoot = Split-Path -Parent $PSScriptRoot
$dataDir = Join-Path $projectRoot '.local\mysql-data'
$logDir = Join-Path $projectRoot '.local'
$mysqld = Join-Path $MysqlBase 'bin\mysqld.exe'

if (-not (Test-Path $mysqld)) {
    throw "找不到 $mysqld，请把 -MysqlBase 改成你的 MySQL 安装目录。"
}

New-Item -ItemType Directory -Force -Path $dataDir, $logDir | Out-Null

$listening = Get-NetTCPConnection -State Listen -LocalPort $Port -ErrorAction SilentlyContinue
if ($listening) {
    Write-Host "端口 $Port 已在监听，MySQL 应该已经启动。"
    exit 0
}

if (-not (Test-Path (Join-Path $dataDir 'mysql'))) {
    Write-Host '初始化 MySQL 数据目录（root 空密码，仅用于本地演示）...'
    & $mysqld --no-defaults --initialize-insecure --basedir=$MysqlBase --datadir=$dataDir --console
    if ($LASTEXITCODE -ne 0) { throw 'MySQL 初始化失败。' }
}

Write-Host "启动 MySQL $Port ..."
Start-Process -FilePath $mysqld -WindowStyle Hidden -ArgumentList @(
    '--no-defaults',
    "--basedir=$MysqlBase",
    "--datadir=$dataDir",
    "--port=$Port",
    '--bind-address=127.0.0.1',
    '--mysqlx=0',
    "--pid-file=$(Join-Path $logDir 'mysql.pid')",
    "--log-error=$(Join-Path $logDir 'mysql-error.log')"
)

for ($i = 0; $i -lt 30; $i++) {
    Start-Sleep -Milliseconds 700
    if (Get-NetTCPConnection -State Listen -LocalPort $Port -ErrorAction SilentlyContinue) {
        Write-Host "MySQL 已启动：127.0.0.1:$Port"
        Write-Host "请再执行 docs/init.sql 创建 library_db 与 library 用户（首次使用）。"
        exit 0
    }
}
throw "MySQL 启动超时，请查看 $(Join-Path $logDir 'mysql-error.log')"
