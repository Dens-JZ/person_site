# 一键构建前后端与服务端产物（Windows PowerShell）
# 用法：在仓库根目录执行 .\deploy\scripts\build-all.ps1

$ErrorActionPreference = "Stop"
$Root = Resolve-Path (Join-Path $PSScriptRoot "..\..")

Write-Host ">>> [1/3] 构建前端 (frontend)..." -ForegroundColor Cyan
Push-Location (Join-Path $Root "frontend")
npm install
npm run build
Pop-Location

Write-Host ">>> [2/3] 构建后台 (admin)..." -ForegroundColor Cyan
Push-Location (Join-Path $Root "admin")
npm install
npm run build
Pop-Location

Write-Host ">>> [3/3] 构建后端 jar (server)..." -ForegroundColor Cyan
Push-Location (Join-Path $Root "server")
mvn -B -DskipTests package
Pop-Location

Write-Host "`n>>> 全部构建完成！产物位置：" -ForegroundColor Green
Write-Host "  - 前台静态文件: frontend\dist\"
Write-Host "  - 后台静态文件: admin\dist\"
Write-Host "  - 后端服务 jar: server\target\person-site-server-0.1.0.jar"
