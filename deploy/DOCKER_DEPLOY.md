# Docker + Docker Compose 部署手册

本方案采用 **Docker Compose 管理后端与数据库 + 宿主机 Nginx 托管前后端静态文件与 HTTPS 反向代理**，兼顾容器化隔离与低内存服务器（1核2G/2核2G）稳定性。

## 架构概览

```text
访客 HTTPS (443) ──> 宿主机 Nginx
   ├── /            ──> /opt/person-site/frontend/  (frontend/dist 静态文件)
   ├── /admin/      ──> /opt/person-site/admin/     (admin/dist 静态文件，Hash 路由)
   ├── /api/        ──> 127.0.0.1:8080              (Docker: person-site-server)
   └── /upload/     ──> 127.0.0.1:8080              (Docker: person-site-server，映射到 /data/upload)
                                                          │
                                                    MySQL 8.0 (Docker: person-site-mysql)
```

---

## 一、前置准备

### 1. 服务器环境
- Linux 云服务器（CentOS / Rocky / Ubuntu / Debian 均可，建议 2G 及以上内存）。
- 已安装 **Docker** 与 **Docker Compose 插件**（`docker compose version` 可用）。
- 已安装 **Nginx**（用于 HTTPS 证书挂载、静态资源托管及反向代理）。
- 已有域名及 SSL 证书（`.pem` / `.key`）。
- 安全组 / 防火墙放行 **80** 和 **443** 端口，**不要对外放行 8080 或 3306 端口**。

### 2. 安装 Docker（如尚未安装）

```bash
curl -fsSL https://get.docker.com | sh
systemctl enable --now docker
```

### 3. 创建服务器部署目录

```bash
mkdir -p /opt/person-site/{frontend,admin}
```

---

## 二、获取源码与配置环境变量

### 1. 克隆项目到服务器（例如 `/opt/person-site-src`）

```bash
git clone <你的仓库地址> /opt/person-site-src
cd /opt/person-site-src/deploy
```

### 2. 配置 `.env`

```bash
cp .env.example .env
vi .env
```

必填项说明：
- `MYSQL_PASSWORD`：MySQL `root` 密码，建议使用字母+数字+符号的强密码。
- `JWT_SECRET`：JWT 签名密钥，**至少 32 位以上随机字符串**，可用以下命令生成：

```bash
openssl rand -base64 48
```

---

## 三、启动后端与数据库容器

`server/Dockerfile` 已配置为**多阶段构建**（容器内自动完成 Maven 编译与打包），服务器无需提前安装 JDK 或 Maven。

```bash
cd /opt/person-site-src/deploy
docker compose up -d --build
```

查看启动日志，确认数据库初始化与服务启动成功：

```bash
docker compose logs -f server
```

本地回环接口验证（正常应返回站点 JSON 数据）：

```bash
curl -s http://127.0.0.1:8080/api/v1/site
```

> 说明：
> - 首次启动时，MySQL 容器会自动挂载 `../server/sql/schema-mysql.sql` 完成建表。
> - Spring Boot 启动时会自动导入 `seed.json` 初始示例数据（仅当文章表为空时执行）。
> - 数据库文件与上传文件分别持久化在 Docker 命名卷 `mysql-data` 和 `upload-data` 中，**执行升级时切勿使用 `docker compose down -v`**，否则会清空数据卷。

---

## 四、构建并部署前后端静态文件

可以在**本机**或**服务器（需安装 Node.js 18+）**构建 `frontend` 和 `admin`。

### 方式 A：在本地构建后上传（推荐，节省服务器内存）

在本地仓库根目录执行构建脚本：
- Windows PowerShell：`.\deploy\scripts\build-all.ps1`（或分别在 `frontend/`、`admin/` 执行 `npm install && npm run build`）
- Linux / macOS：`bash deploy/scripts/build-all.sh`

将构建产物上传到服务器对应目录：

```bash
scp -r frontend/dist/* root@你的服务器IP:/opt/person-site/frontend/
scp -r admin/dist/*    root@你的服务器IP:/opt/person-site/admin/
```

### 方式 B：直接在服务器构建

```bash
cd /opt/person-site-src/frontend && npm install && npm run build && cp -r dist/* /opt/person-site/frontend/
cd /opt/person-site-src/admin    && npm install && npm run build && cp -r dist/* /opt/person-site/admin/
```

---

## 五、配置 Nginx 与 HTTPS

### 1. 放置 SSL 证书

```bash
mkdir -p /etc/nginx/ssl
# 将你的证书文件上传至 /etc/nginx/ssl/，例如：
# /etc/nginx/ssl/your-domain.pem
# /etc/nginx/ssl/your-domain.key
```

### 2. 复制并修改 Nginx 配置

```bash
cp /opt/person-site-src/deploy/nginx/person-site.conf /etc/nginx/conf.d/person-site.conf
vi /etc/nginx/conf.d/person-site.conf
```

重点修改以下两处：
1. 将 `server_name example.com www.example.com;` 改为你的实际域名。
2. 将 `ssl_certificate` 和 `ssl_certificate_key` 改为你的实际证书路径。

### 3. 检查并重载 Nginx

```bash
nginx -t && systemctl reload nginx
```

### 4. 访问验证
- 前台站点：`https://你的域名/`
- 管理后台：`https://你的域名/admin/`（注意末尾斜杠）

---

## 六、上线后必做安全检查

1. **修改默认管理员密码**：
   - 默认管理员账号：`admin` / `admin123`。
   - 登录后请立即进入后台「**账号设置**」页面修改密码，并在「**站点配置**」中完善你的个人资料、备案号与底部链接。
2. **确认端口未暴露**：确保 `8080` 和 `3306` 未在云安全组放行。

---

## 七、日常升级与备份

### 1. 代码更新与重新发布

```bash
cd /opt/person-site-src
git pull

# 1. 若后端代码有更新：重新构建并启动容器
cd /opt/person-site-src/deploy
docker compose up -d --build server

# 2. 若前后端有更新：重新构建 dist 并覆盖 /opt/person-site/frontend 与 admin
```

> 若新版本涉及数据库表结构变更，请先查看 `server/sql/` 下的升级脚本并按需执行。

### 2. 数据备份与恢复

```bash
mkdir -p /opt/backup

# 备份 MySQL 数据库（建议加入 crontab 每日执行）
docker exec person-site-mysql sh -c 'mysqldump -uroot -p"$MYSQL_ROOT_PASSWORD" person_site' | gzip > /opt/backup/site-$(date +%F).sql.gz

# 备份上传的图片资源
docker run --rm -v deploy_upload-data:/data -v /opt/backup:/backup alpine tar -czf /backup/upload-$(date +%F).tar.gz -C /data .
```

恢复数据库示例：

```bash
gunzip -c /opt/backup/site-2026-01-01.sql.gz | docker exec -i person-site-mysql mysql -uroot -p person_site
```

---

## 八、常见问题排查

| 现象 | 排查方向 |
| --- | --- |
| 访问 `/api/` 报 502 | 执行 `docker compose ps` 和 `docker compose logs server`，确认容器健康且端口监听在 `127.0.0.1:8080` |
| 前台刷新子页面报 404 | 检查 Nginx 中 `location /` 是否配置了 `try_files $uri $uri/ /index.html;` |
| `/admin/` 静态资源 404 或白屏 | 确认使用 `https://你的域名/admin/`（带斜杠）访问，且 Nginx 中 `location ^~ /admin/` 使用 `^~` 前缀匹配 |
| 上传图片返回 403/404 | 检查 Nginx `client_max_body_size 20m;` 及 `/upload/` 反代规则是否生效 |
