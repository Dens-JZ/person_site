# Person Site · 全栈个人网站与内容管理系统

一个前后端分离、开箱即用的个人主页与技术博客系统，包含**前台展示站**、**内容管理后台**与 **Spring Boot 后端服务**，支持本地 H2 零配置启动与生产环境 Docker / 裸机一键部署。

---

## 在线体验

| 项目 | 地址 |
| --- | --- |
| 个人站点 | https://djzhwq.cn |

---

## 作品图集

以下截图展示前台展示站与内容管理后台的主要页面。图片存放于 `images/`，使用仓库相对路径引用。

### 前台展示站

| 模块 | 预览 | 说明 |
| --- | --- | --- |
| 首页 | <img src="images/首页1.png" alt="首页预览1" width="640"><br><img src="images/首页2.png" alt="首页预览2" width="640"><br><img src="images/首页3.png" alt="首页预览3" width="640"> | 打字机动态介绍、技术栈图标滚动墙、精选项目、教育与工作经历时间线、荣誉与证书精选预览 |
| 项目页 | <img src="images/项目页1.png" alt="项目列表页" width="640"><br><img src="images/项目页2.png" alt="项目详情页" width="640"> | 项目分类筛选与关键词搜索，详情页支持 Markdown 渲染与代码高亮 |
| 博客页 | <img src="images/博客页1.png" alt="博客列表页" width="640"><br><img src="images/博客页2.png" alt="博客详情页" width="640"> | 后端分页、置顶文章大卡、URL 状态同步与文章详情 Markdown 渲染 |
| 荣誉页 | <img src="images/荣誉页.png" alt="荣誉与证书页" width="640"> | 支持时间轴、荣誉墙、3D 环形轨道三种前台展示视图（由后台配置驱动） |

### 内容管理后台

| 模块 | 预览 | 说明 |
| --- | --- | --- |
| 登录页 | <img src="images/管理-登录页.png" alt="后台登录页" width="640"> | JWT 登录鉴权，浅色系悬浮卡片与手绘风 SVG 角色动效 |
| 仪表盘 | <img src="images/管理-仪表盘.png" alt="后台仪表盘" width="640"> | 文章、项目、荣誉、经历数据统计与总阅读量、最近文章概览 |
| 文章管理 | <img src="images/管理-文章管理.png" alt="文章管理" width="640"> | 文章列表筛选、单篇置顶与分栏实时预览 Markdown 编辑器 |
| 项目管理 | <img src="images/管理-项目管理.png" alt="项目管理" width="640"> | 项目列表管理、首页精选开关、排序与共用 Markdown 编辑器 |
| 技能图标 | <img src="images/管理-技能图标.png" alt="技能图标管理" width="640"> | 前台技术栈滚动流图标管理，支持内置图标库与自定义上传 |
| 荣誉证书 | <img src="images/管理-荣誉证书.png" alt="荣誉证书管理" width="640"> | 荣誉与证书分 Tab 管理，可配置前台展示模式与环形转速 |
| 经历管理 | <img src="images/管理-经历管理.png" alt="经历管理" width="640"> | 教育经历与工作经历 Tab 切换及 CRUD 管理 |
| 技能管理 | <img src="images/管理-技能管理.png" alt="技能管理" width="640"> | 技能分组卡片式编辑，支持整组保存 |
| 站点配置 | <img src="images/管理-站点配置.png" alt="站点配置" width="640"> | Logo、头像、打字机文案、联系方式、社交二维码与备案号全局配置 |
| 底部链接 | <img src="images/管理-底部链接.png" alt="底部链接配置" width="640"> | 自定义页脚分组标题、链接地址、图标与排序 |
| 账号设置 | <img src="images/管理-账号设置.png" alt="账号设置" width="640"> | 管理员昵称与密码修改（校验原密码） |

---

## 核心特性

### 前台展示站（`frontend/`）
- **首页（`/`）**：打字机动态介绍、技术栈图标滚动墙、精选项目、教育与工作经历时间线、荣誉与证书精选预览。
- **项目展示（`/project`、`/project/:id`）**：支持分类筛选与关键词搜索，项目详情支持 Markdown 渲染与代码高亮。
- **技术博客（`/blog`、`/blog/:id`）**：后端分页（10 篇/页）、URL 查询参数同步、文章置顶大卡、Markdown 渲染与阅读量统计。
- **荣誉与证书（`/honor`）**：支持后台配置三种展示视图（时间轴 / 荣誉墙 / 3D 环形轨道）。
- **优雅降级**：后端不可达时自动回退本地示例数据（`frontend/src/data/portfolio.ts`），支持纯前端预览。

### 内容管理后台（`admin/`）
- **Markdown 工作台**：文章与项目共用可视化 Markdown 工具栏（标题/加粗/代码块/表格/引用等），支持左右分栏实时预览与粘贴截图自动上传。
- **全板块动态配置**：仪表盘统计、文章管理（含单篇置顶）、项目管理、技能分组与技能图标管理、荣誉/证书管理（含前台展示模式配置）、教育与工作经历管理。
- **站点与品牌定制**：支持站点 Logo、头像、打字机文案、联系方式、社交二维码、备案号与底部链接分组配置，保存后前后台即时同步。
- **安全与账号**：基于 JWT 鉴权，支持后台修改管理员昵称与密码。

### 后端服务（`server/`）
- **轻量可靠**：Spring Boot 3.4 + MyBatis-Plus + JWT + BCrypt，统一 RESTful 响应规范。
- **零配置本地开发**：默认启用 H2 内存数据库，首次启动自动建表并导入 `seed.json` 示例数据。
- **生产就绪**：提供 MySQL 8 建表脚本、启动幂等自愈与本地文件上传映射（`/upload/**`）。

---

## 技术栈

| 模块 | 技术栈 |
| --- | --- |
| 前台 (`frontend/`) | Vue 3.5, TypeScript, Vite 6, Element Plus, Vue Router (History), marked, highlight.js |
| 后台 (`admin/`) | Vue 3.5, TypeScript, Vite 6, Element Plus, Vue Router (Hash, `base=/admin/`) |
| 后端 (`server/`) | JDK 17, Spring Boot 3.4.1, MyBatis-Plus 3.5.7, JJWT 0.12.5, H2 / MySQL 8 |
| 部署 (`deploy/`) | Docker, Docker Compose, Nginx, systemd |

---

## 项目结构

```text
person_site/
├─ frontend/    # 前台展示站（Vue3 + Vite + TS）
├─ admin/       # 内容管理后台（Vue3 + Vite + TS，Hash 路由）
├─ server/      # 后端 API 服务（Spring Boot 3 + MyBatis-Plus + JWT）
├─ deploy/      # 生产部署配置、打包脚本与部署文档
├─ docs/        # 项目协作规范与架构设计文档（CONSENSUS.md）
├─ images/      # 作品图集截图
├─ LICENSE      # MIT 开源协议
└─ README.md    # 项目总览
```

---

## 本地开发（三服务联调）

### 环境要求
- JDK 17+ & Maven 3.9+
- Node.js 18+ & npm

### 启动步骤

分别在三个终端启动后端、前台和后台：

| 服务 | 目录 | 启动命令 | 访问地址 |
| --- | --- | --- | --- |
| 后端 | `server/` | `mvn spring-boot:run` | `http://localhost:8080` |
| 前台 | `frontend/` | `npm install && npm run dev` | `http://localhost:5173` |
| 后台 | `admin/` | `npm install && npm run dev` | `http://localhost:5174/admin` |

> 默认后台管理员账号：`admin` / `admin123`（来自 `server/src/main/resources/seed/seed.json`，**上线前请务必修改密码**）。

---

## 生产部署

项目在 `deploy/` 目录提供了完整且独立的部署方案与一键构建脚本：

- **Docker + Docker Compose 部署（推荐）**：详见 [deploy/DOCKER_DEPLOY.md](deploy/DOCKER_DEPLOY.md)
- **裸机（JDK 17 + MySQL 8 + systemd + Nginx）部署**：详见 [deploy/BARE_METAL_DEPLOY.md](deploy/BARE_METAL_DEPLOY.md)

一键构建全部产物：
- Windows PowerShell：`.\deploy\scripts\build-all.ps1`
- Linux / macOS：`bash deploy/scripts/build-all.sh`

---

## 开源协议

本项目基于 [MIT License](LICENSE) 开源。
