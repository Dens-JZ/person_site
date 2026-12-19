#!/usr/bin/env bash
# 一键构建前后端与服务端产物（Linux / macOS）
# 用法：在仓库根目录执行 bash deploy/scripts/build-all.sh

set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"

echo ">>> [1/3] 构建前端 (frontend)..."
(cd "$ROOT_DIR/frontend" && npm install && npm run build)

echo ">>> [2/3] 构建后台 (admin)..."
(cd "$ROOT_DIR/admin" && npm install && npm run build)

echo ">>> [3/3] 构建后端 jar (server)..."
(cd "$ROOT_DIR/server" && mvn -B -DskipTests package)

echo ""
echo ">>> 全部构建完成！产物位置："
echo "  - 前台静态文件: frontend/dist/"
echo "  - 后台静态文件: admin/dist/"
echo "  - 后端服务 jar: server/target/person-site-server-0.1.0.jar"
