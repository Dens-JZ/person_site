# 部署指南导航（deploy/）

本目录包含个人网站系统的生产环境部署配置、打包脚本与操作手册，提供两种部署方案，请按需选择：

| 文档 | 适用场景 | 核心技术栈 |
| --- | --- | --- |
| [DOCKER_DEPLOY.md](./DOCKER_DEPLOY.md) | **推荐**：云主机容器化部署，环境隔离、升级回滚方便 | Docker + Docker Compose（MySQL 8 + Spring Boot 多阶段构建）+ 宿主机 Nginx |
| [BARE_METAL_DEPLOY.md](./BARE_METAL_DEPLOY.md) | 服务器已有原生 MySQL / JDK 环境，或希望直接用 `systemd` 托管进程 | JDK 17 + MySQL 8 + systemd + Nginx |

## 目录文件说明

```text
deploy/
├─ DOCKER_DEPLOY.md             # Docker + Docker Compose 部署完整手册
├─ BARE_METAL_DEPLOY.md         # 裸机（systemd + MySQL + Nginx）部署完整手册
├─ README.md                    # 本导航说明
├─ docker-compose.yml           # MySQL 8 + Server 容器编排
├─ .env.example                 # Docker 环境变量模板（需复制为 .env）
├─ nginx/
│  └─ person-site.conf          # Nginx 静态托管与反向代理配置模板
├─ systemd/
│  └─ person-site.service       # 裸机部署 systemd 服务配置模板
└─ scripts/
   ├─ build-all.ps1             # Windows 一键构建脚本（前后端 + 后端 jar）
   └─ build-all.sh              # Linux/macOS 一键构建脚本
```
