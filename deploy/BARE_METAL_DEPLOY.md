# 裸机部署手册（JDK 17 + MySQL 8 + systemd + Nginx）

如果你更倾向于在服务器直接运行 Java 进程、不引入 Docker，可按本手册使用 `systemd` 托管后端服务，配合宿主机 MySQL 8 与 Nginx 完成部署。

## 架构概览

```text
访客 HTTPS (443) ──> 宿主机 Nginx
   ├── /            ──> /opt/person-site/frontend/  (frontend/dist)
   ├── /admin/      ──> /opt/person-site/admin/     (admin/dist)
   ├── /api/        ──> 127.0.0.1:8080              (systemd: person-site.service)
   └── /upload/     ──> 127.0.0.1:8080              (/opt/person-site/upload)
                                                          │
                                                    宿主机 MySQL 8.0 (127.0.0.1:3306)
```

---

## 一、服务器基础环境准备

请确保服务器已安装以下基础软件：
1. **JDK 17**：`java -version` 确认版本为 17。
2. **MySQL 8.0**：运行在本机或内网，字符集支持 `utf8mb4`。
3. **Nginx**：用于静态文件托管与 HTTPS 反向代理。
4. （可选）**Maven 3.9+ & Node.js 18+**：如果在本地打包后上传到服务器，则服务器无需安装 Maven 和 Node.js。

创建标准化部署目录：

```bash
mkdir -p /opt/person-site/{server,frontend,admin,upload}
```

---

## 二、初始化 MySQL 数据库

将仓库中的 `server/sql/schema-mysql.sql` 上传到服务器（或直接在服务器克隆仓库后执行）：

```bash
mysql -u root -p < server/sql/schema-mysql.sql
```

该脚本会自动创建 `person_site` 数据库及全部所需数据表（含 `sys_user`、`article`、`project`、`skill_icon`、`honor` 等）。

---

## 三、本地构建与上传产物

在本地开发机仓库根目录执行一键构建脚本：
- **Windows PowerShell**：`.\deploy\scripts\build-all.ps1`
- **Linux / macOS**：`bash deploy/scripts/build-all.sh`

构建完成后，将产物上传到服务器对应目录：

```bash
# 后端 jar 包
scp server/target/person-site-server-0.1.0.jar root@你的服务器IP:/opt/person-site/server/

# 前台与后台静态文件
scp -r frontend/dist/* root@你的服务器IP:/opt/person-site/frontend/
scp -r admin/dist/*    root@你的服务器IP:/opt/person-site/admin/
```

---

## 四、配置 systemd 托管后端服务

### 1. 复制服务模板并修改环境变量

```bash
cp deploy/systemd/person-site.service /etc/systemd/system/person-site.service
vi /etc/systemd/system/person-site.service
```

重点检查并修改以下配置项：
- `User=`：改为你的运行用户（例如 `root` 或专用服务账号，需确保对 `/opt/person-site/upload` 有读写权限）。
- `MYSQL_HOST` / `MYSQL_PORT` / `MYSQL_DB` / `MYSQL_USER` / `MYSQL_PASSWORD`：填写你的 MySQL 连接信息。
- `JWT_SECRET`：替换为 ≥ 32 位的随机密钥（可用 `openssl rand -base64 48` 生成）。
- `UPLOAD_DIR`：保持 `/opt/person-site/upload`。

### 2. 启动并设置开机自启

```bash
systemctl daemon-reload
systemctl enable --now person-site
```

### 3. 检查运行状态与日志

```bash
systemctl status person-site
journalctl -u person-site -f
```

使用 `curl` 验证接口是否就绪：

```bash
curl -s http://127.0.0.1:8080/api/v1/site
```

---

## 五、配置 Nginx 与 HTTPS

### 1. 上传 SSL 证书

```bash
mkdir -p /etc/nginx/ssl
# 将证书上传至 /etc/nginx/ssl/your-domain.pem 与 your-domain.key
```

### 2. 部署 Nginx 配置

```bash
cp deploy/nginx/person-site.conf /etc/nginx/conf.d/person-site.conf
vi /etc/nginx/conf.d/person-site.conf
```

将配置中的 `example.com` 和证书路径修改为你的实际域名与证书路径，然后校验并重载：

```bash
nginx -t && systemctl reload nginx
```

### 3. 访问验证
- 前台站点：`https://你的域名/`
- 管理后台：`https://你的域名/admin/`

---

## 六、上线后必做安全检查

1. **修改默认管理员密码**：首次启动会自动初始化默认管理员 `admin / admin123`，请立即登录后台「**账号设置**」修改密码。
2. **防火墙策略**：云主机安全组只放行 `80`、`443`（以及 SSH 端口），不要对外开放 `8080` 和 `3306`。

---

## 七、日常升级与备份

### 1. 升级流程

```bash
# 本地重新构建并上传新产物后，在服务器执行：
systemctl restart person-site
# 前端与后台静态文件直接覆盖 /opt/person-site/frontend/ 与 /opt/person-site/admin/ 即可
```

### 2. 数据备份

```bash
mkdir -p /opt/backup
mysqldump -u root -p person_site | gzip > /opt/backup/site-$(date +%F).sql.gz
tar -czf /opt/backup/upload-$(date +%F).tar.gz /opt/person-site/upload
```

---

## 八、常见问题排查

| 现象 | 排查方向 |
| --- | --- |
| `person-site` 服务启动失败 | 执行 `journalctl -u person-site -n 100 --no-pager` 查看报错，重点检查 MySQL 密码、库名与端口 |
| 上传图片失败或无权限 | 检查 `User=` 对应的系统用户是否拥有 `/opt/person-site/upload` 写权限 |
| 访问 `/api/` 报 502 | 确认 `systemctl status person-site` 为 `active (running)` 且监听 `8080` 端口 |
| 前台刷新报 404 / 后台白屏 | 检查 Nginx 配置中 `try_files` 与 `location ^~ /admin/` 是否正确配置 |
