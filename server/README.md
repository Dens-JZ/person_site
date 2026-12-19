# person-site-server 后端服务

Spring Boot 3.4 + JDK 17 + MyBatis-Plus 3.5.7 + JWT 的个人网站后端。

## 运行

```bash
cd server
mvn spring-boot:run                 # 默认 dev：H2 内存库，零配置，首次启动自动灌入种子数据
mvn spring-boot:run -Pprod          # 生产：读取环境变量连接 MySQL
```

生产打包：

```bash
mvn -DskipTests package
SPRING_PROFILES_ACTIVE=prod java -jar target/person-site-server-0.1.0.jar
```

生产环境环境变量：`MYSQL_HOST / MYSQL_PORT / MYSQL_DB / MYSQL_USER / MYSQL_PASSWORD / JWT_SECRET / UPLOAD_DIR`

- MySQL 建表脚本：`sql/schema-mysql.sql`（含建库语句，utf8mb4）
- 上传文件默认保存到 `./upload`（dev）/ `/opt/person-site/upload`（prod），通过 `/upload/**` 静态访问

## 默认管理员账号（种子数据）

| 用户名 | 密码 |
|--------|--------|
| admin | admin123 |

> 正式部署前务必在数据库中修改密码（BCrypt 加密存储）。

## API 一览

### 公开接口（前台站点）

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | /api/v1/site | 个人简介 + 技能分组 + 页脚链接（footerLinks） |
| GET | /api/v1/site/experiences | 教育经历 + 工作经历 |
| GET | /api/v1/projects?category&keyword | 项目列表（支持分类/关键词筛选） |
| GET | /api/v1/projects/{id} | 项目详情 |
| GET | /api/v1/articles?page&size&category&keyword | 文章分页（列表项不含正文；keyword 覆盖标题/摘要/标签） |
| GET | /api/v1/articles/categories | 已发布文章分类列表（前台筛选） |
| GET | /api/v1/articles/all | 文章全量（兼容旧接口，前台列表已不再使用） |
| GET | /api/v1/articles/{id} | 文章详情（阅读量 +1） |
| GET | /api/v1/honors | 荣誉列表 |
| GET | /api/v1/honors/settings | 荣誉页展示设置（展示类型 / 环形转速） |

### 认证

| 方法 | 路径 | 说明 |
|---|---|---|
| POST | /api/auth/login | 登录，返回 JWT（7 天有效） |
| GET | /api/auth/me | 当前用户 |
| GET | /api/admin/account | 当前管理员账号信息（用户名 / 昵称） |
| PUT | /api/admin/account/profile | 修改昵称 |
| PUT | /api/admin/account/password | 修改密码（校验原密码） |

### 管理端（需 Authorization: Bearer {token}）

| 方法 | 路径 | 说明 |
|---|---|---|
| GET/POST | /api/admin/articles | 文章列表 / 新建（列表项含 pinned / updatedAt） |
| PUT/DELETE | /api/admin/articles/{id} | 修改 / 删除（软删） |
| PUT | /api/admin/articles/{id}/pin | 置顶 / 取消置顶（全站只允许一篇，不改更新时间） |
| GET/POST | /api/admin/projects | 项目列表 / 新建 |
| PUT/DELETE | /api/admin/projects/{id} | 修改 / 删除（软删） |
| GET/POST | /api/admin/honors | 荣誉/证书列表 / 新建（level: 荣誉 / 证书） |
| GET/PUT | /api/admin/honors/settings | 荣誉页展示设置：展示类型（timeline/grid/ring）与环形转速 |
| PUT/DELETE | /api/admin/honors/{id} | 修改 / 删除 |
| GET/POST | /api/admin/educations | 教育经历管理 |
| GET/POST | /api/admin/works | 工作经历管理 |
| GET/PUT | /api/admin/site/config | 站点配置整存整取 |
| GET/PUT | /api/admin/site/footer-links | 页脚分组与链接配置（JSON，全量保存） |
| PUT | /api/admin/skills | 技能分组全量保存 |
| POST | /api/admin/upload | 图片上传（multipart，返回 /upload/... URL） |

统一响应格式：`{ code: 0 成功 / 1 业务失败, message, data }`；未登录访问管理端返回 HTTP 401。

## 启动自愈（兼容老库）

生产库不会自动执行建表脚本，以下逻辑在每次启动时幂等执行：

- `SkillIconInitializer`：`skill_icon` 表缺失则建表；表为空则从 `seed/seed.json` 回填 16 个内置图标。
- `HonorLevelMigrator`：历史 `level = 成果` 或空值统一归入 `荣誉`（新版只有「荣誉 / 证书」两类）。

> 荣誉页展示配置存于 `site_config` 的 `honor_display_type` / `honor_ring_period`，缺失时自动回退 `timeline` / `60`，老库无需手工加字段。

## 数据表

`sys_user`、`article`、`project`、`honor`、`education`、`work_experience`、`skill`、`site_config`、`upload_file`

## 数据库升级

本版本（2026-11 博客二期）需要给 `article` 增加置顶字段：

```bash
mysql -u root -p person_site < sql/upgrade-2026-11-blog-footer.sql
```

页脚链接存 `site_config` 的 `footer_links` JSON 键，不需要新增表。

种子数据位于 `src/main/resources/seed/seed.json`，仅当文章表为空时导入。
