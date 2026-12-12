# 生成“代码与依赖分离”的发布包：target/SpringbootLibrary2026.jar + target/lib/
$ErrorActionPreference = 'Stop'
$projectRoot = Split-Path -Parent $PSScriptRoot
Set-Location $projectRoot
mvn clean package -DskipTests
if ($LASTEXITCODE -ne 0) { throw 'Maven 打包失败。' }

$jar = Join-Path $projectRoot 'target\SpringbootLibrary2026.jar'
$lib = Join-Path $projectRoot 'target\lib'
Write-Host ''
Write-Host '打包完成：'
Write-Host "  代码：$jar"
Write-Host "  依赖：$lib"
Write-Host "  启动：java -jar `"$jar`""
