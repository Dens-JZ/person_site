# 后台管理系统 · 协作共识（Living Document）

> 目的：把跨会话达成的共识固化下来，避免每次重新摸索、重复讨论或回退已定方案。
> 规则：
> 1. **每次会话开始先读本文档**，再动代码。
> 2. 新共识先追加到「决策记录」，再改代码；代码与文档冲突时以最新决策记录为准。
> 3. 标注 `【待确认】` 的内容只是现状推断，未经用户确认，不得当作既定需求。
> 4. 本文档只记录结论，不记录过程。
>
> 最后更新：2026-10-30（基线建立）

---

## 1. 项目定位与工作边界

个人网站（djzhwq.cn），单人维护，四个子工程：

| 工程 | 角色 | 技术栈 | 本地地址 |
|---|---|---|---|
| `frontend/` | 前台展示站 | Vue3 + Vite + TS + Element Plus | http://localhost:5173 |
| `admin/` | 内容管理后台 | Vue3 + Vite + TS + Element Plus，base=`/admin/`，**hash 路由** | http://localhost:5174/admin |
| `server/` | 后端 API | Spring Boot 3.4 + MyBatis-Plus 3.5.7 + JWT，JDK 17 | http://localhost:8080 |
| `deploy/` | 部署 | docker-compose(MySQL8+server) + nginx + systemd | 生产 djzhwq.cn |

**边界共识：**

- 本项目是**个人内容站**，不做多用户、多租户、RBAC 角色体系、审批流、评论、站内搜索服务化等重功能。
- 后台的优化目标：**低认知负担、少跳转、即改即生效**；不为"架构完整"引入额外中间件。
- 前台在后端不可用时会回退 `frontend/src/data/portfolio.ts` 的本地 mock，这是刻意设计，不是 bug。
- 管理端与前台**不共用组件库**，各自独立构建、独立发布。

---

## 2. 不可回退的技术约定（改动前必须确认）

### 2.1 API 契约

- 统一响应：`{ code, message, data }`；`code = 0` 成功，非 0 业务失败。
- 业务失败仍返回 **HTTP 200 + code≠0**；仅**未登录/Token 失效返回 HTTP 401**。
- 管理端接口前缀 `/api/admin/**`，前台公开接口前缀 `/api/v1/**`，认证 `/api/auth/**`。
- 鉴权：`Authorization: Bearer {jwt}`；拦截器覆盖 `/api/admin/**` 与 `/api/auth/me`。
- JWT 有效期 7 天（168h），载荷含 `uid` 与 username（subject）。

### 2.2 前端约定

- token 存 `localStorage`：`site_token`；用户名 `site_user_name`。
- 所有请求走 `admin/src/api/client.ts`：自动带 token、401 时清 token 并跳 `#/login`。
- **FormData 上传不得手动设置 `Content-Type`**，否则 boundary 丢失。
- 管理端必须保持 **hash 路由**（`#/dashboard`），原因：与前台 history 路由及 nginx `/admin/` 子路径共存，避免额外 rewrite 规则。
- 路由守卫只判断本地是否有 token，不在路由层校验有效性（由首个 API 的 401 兜底）。

### 2.3 后端约定

- 字段：Java/JSON 用 camelCase，数据库用 snake_case，靠 `map-underscore-to-camel-case`。
- 列表型字段（`tags`、`highlights`、`responsibilities`、`techStack`）以 **JSON 字符串**存 `TEXT`，实体上用 `@TableField(typeHandler = JacksonTypeHandler.class)` + `@TableName(autoResultMap = true)`。
- 主键：MyBatis-Plus `assign_id`（雪花）；但文章/项目由前端生成 24 位 ID 传入。
- 逻辑删除：仅 `article`、`project` 有 `is_deleted`（`@TableLogic`）；`honor/education/work/skill/skill_icon` 为物理删除。
- 时间字段 `created_at/updated_at` 由 `MetaFieldHandler` 自动填充；Jackson 时区 `GMT+8`。
- 上传：存 `${site.upload-dir}/yyyy/MM/uuid.ext`，URL 为 `/upload/yyyy/MM/uuid.ext`，记录写入 `upload_file` 表；静态访问由后端 `/upload/**` 提供，生产由 nginx 反代。
- 上传扩展名白名单：`jpg/jpeg/png/gif/webp/svg/ico/bmp`；单文件 10MB、单请求 20MB。

### 2.4 部署约定

- nginx `root` 指向前台 dist；`/admin/` 用 **`^~`** 前缀 + alias，避免被静态资源正则 location 抢占。
- `/api/`、`/upload/` 均反代到 `127.0.0.1:8080`。
- 生产必须改：数据库密码、`JWT_SECRET`、默认管理员密码。
- 生产用 MySQL，建表脚本 `server/sql/schema-mysql.sql`；dev 用 H2 内存库自动建表 + 仅空库时导入 `seed.json`。

---

## 3. 已确定的产品/交互决策

### 3.1 后台页面与职责

| 页面 | 已定行为 |
|---|---|
| 登录 | 用户名+密码换 JWT；不做注册、找回密码、验证码 |
| 仪表盘 | 文章/项目/荣誉/经历统计 + 总阅读量 + 最近文章 |
| 文章管理 | 列表搜索/分类筛选/状态标签；进入独立编辑页（非弹窗） |
| 文章编辑 | Markdown **左右分栏实时预览**（highlight.js 高亮）；**可视化工具栏**（H1/H2/H3、加粗/斜体/删除线、行内代码/代码块、列表/引用、链接/图片、表格/分割线，按选区生效）；粘贴截图自动上传 |
| 项目管理 | 列表 + 独立编辑页；分类可自建；`content` 为 Markdown 正文；`cover` 卡片封面；`featured` 首页精选；`sortOrder` 排序；编辑器与文章共用同一套工具栏 |
| 技能图标 | 独立页面管理前台技术栈滚动流的图标（名称/图标/排序/启用） |
| 荣誉证书 | 两个 Tab：**荣誉**（优秀毕业生、优秀班干部、奖学金、竞赛获奖等）/ **证书**（驾驶证、英语等级、普通话、职业资格等）；不再使用「成果」分类；顶部「前台展示设置」可选时间轴 / 荣誉墙 / 环形，环形时配置转速 |
| 经历管理 | Tab 切换教育/工作经历，弹窗 CRUD |
| 技能管理 | 分组卡片式编辑，**整组全量保存**（`PUT /api/admin/skills`，先删后插） |
| 站点配置 | 整存整取；Logo/头像/二维码支持上传；保存后前台即时生效 |

### 3.2 Markdown 编辑器决策

- 使用 **原生 textarea + marked 预览 + 统一工具栏**，不引入富文本/CodeMirror/Monaco（保持轻量，Markdown 为唯一内容格式）。
- 工具栏为共享组件 `admin/src/components/MarkdownToolbar.vue`，语法转换逻辑在 `admin/src/utils/markdownFormat.ts`；文章、项目编辑器必须共用，不各写一套。
- 交互约定：有选区时包裹选区；无选区时插入占位符并**自动选中占位符**，用户直接输入即可替换；标题/列表/引用按整行处理，重复点击同一标题可取消。
- 图片上传成功即插入 `![原文件名](/upload/...)`，插入到光标位置。
- 文章正文允许 HTML 直出（marked 未做 sanitize）—— **【待确认】是否要引入 DOMPurify**。

### 3.3 荣誉 / 证书决策

- `honor.level` 只有两个语义值：`荣誉`、`证书`；「成果」已废弃，启动时由 `HonorLevelMigrator` 幂等归入 `荣誉`（不丢数据）。
- 后台按 Tab 分组维护，新增时自动带当前 Tab 的类型；通过编辑弹窗可在两类之间移动。
- 前台 `/honor` 按「荣誉 → 证书」固定顺序分组；首页只展示「荣誉」，证书不进首页。
- 前台 mock 数据（`frontend/src/data/portfolio.ts`）同步使用 `'荣誉' | '证书'`。

### 3.4 项目 Markdown 化（已完成）

- 项目详情正文统一为 `content`（Markdown），替代原先 `description/highlights/responsibilities` 作为详情渲染来源。
- 旧数据由 `ProjectContentMigrator` 在启动时幂等拼接迁移（项目简介/主要工作/项目亮点）。
- 表单字段 `description/highlights/responsibilities` 仍保留在模型与后台（用于卡片/兼容），但**详情以 `content` 为准**。

### 3.5 站点配置键（`site_config`，KV 表）

`logo_text`、`logo_image`、`avatar_image`、`name`、`motto`、`typing`(JSON 数组字符串)、`intro`、`contact_email`、`contact_phone`、`contact_github`、`contact_location`、`qr_wechat`、`qr_douyin`、`qr_xiaohongshu`、`beian`、`beian_police`、`copyright`。

- 新增配置项时：`SiteController` 出参、`ConfigView` 表单、`seed.json` 三处同步，缺一不可。
- 保存为逐键 upsert，**不会删除**已废弃键。
- `logo_text` 的定位：**未上传 Logo 图片时的文字徽章兜底**。用于前台导航栏、页脚品牌位、首页 Hero 头像、文章详情作者头像。上传 `logo_image` 后导航/页脚改用图片，但 `logo_text` 仍作为其他头像类位置的兜底，因此不能删除。

### 3.6 技能图标数据自愈

- `skill_icon` 是后加的表，老库（生产 MySQL）没有该表，且 `DataInitializer` 只在空库执行，曾导致后台「技能图标」页空白。
- 现由 `SkillIconInitializer`（`@Order(60)`）启动时：幂等 `CREATE TABLE IF NOT EXISTS` → 表为空则用 `seed.json` 的 16 个内置图标回填；已有数据不动。
- 该逻辑同时兼容 H2（dev）与 MySQL（prod），可安全重复执行。

### 3.7 登录页视觉决策

- 布局：**单一浅色背景**（白到极浅蓝的柔和渐变），左侧品牌 + 卡通桌面角色，右侧**悬浮白色登录卡**；不再使用深色/紫色背景、网格底纹或左右不同底色分区。
- 角色：`admin/src/components/Mascot.vue`，纯 SVG 手绘风桌面小伙伴（耳机 + 笔记本 + 绿植 + 咖啡），不依赖外部图片。
  - 动效：整体轻微漂浮、眨眼、右手挥手、咖啡蒸汽、绿植摆动、星星闪烁、对话气泡飘动；
  - 全部为 CSS 动画，遵循 `prefers-reduced-motion`。
- 品牌字体与前台页脚同源（Cinzel，`admin/src/assets/fonts/`）；登录卡白色、24px 圆角、柔和投影，入场时淡入上浮。
- 明确避免：纯色大底、紫蓝渐变光斑堆叠、"AI 生成感"的居中玻璃卡片。
- 登录请求统一走 `api.post`（遵循 `VITE_API_BASE`），已登录访问 `#/login` 自动回工作台；页面上不展示默认账号密码。

### 3.8 后台整体视觉规范（2026-10-30 起）

- **浅色系**：侧边栏白色、页面底色 `#f6f8fc` + 极淡靛蓝/青色径向光晕；不再使用深色侧边栏/深色登录背景。
- 主色仍是靛蓝 `#4f46e5`；激活菜单用 `#eef2ff` 底 + 左侧 3px 指示条。
- 卡片：14px 圆角、1px `#e9edf5` 描边、柔和阴影；表格表头 `#f8fafc`，行悬停 `#f7f9ff`。
- 动效原则：只做「轻、短、可预期」的动效，不阻塞操作。
  - 路由切换：淡入 + 上移 10px（0.22s）；
  - 卡片进入：`card-rise` 0.4s，仪表盘统计卡按 60ms 递增延迟；
  - 悬停：统计卡上浮 3px + 阴影、图标轻微放大、按钮上浮 1px；
  - 侧边栏激活指示条 `bar-in`，Logo 悬停轻微旋转；
  - 全局支持 `prefers-reduced-motion: reduce`，自动关闭动画。
- 新增页面直接复用 `.page-card` / `.toolbar`，即可自动获得入场动效与浅色卡片样式。
- 后台品牌与站点配置同源：`admin/src/stores/brand.ts` 读取公开接口 `/api/v1/site` 的 `logoText / logoImage / avatarImage / name`；站点配置保存成功后通过 `applyAdminBrand` 即时同步侧边栏 Logo、副标题与顶栏头像，无需刷新。

### 3.9 荣誉页展示配置（2026-10-31）

- 配置存于 `site_config`：
  - `honor_display_type`：`timeline` / `grid` / `ring`，默认 `timeline`；
  - `honor_ring_period`：环形每圈秒数，默认 `60`，允许 `20 ~ 180`。
- 接口：
  - 公开：`GET /api/v1/honors/settings`；
  - 后台：`GET/PUT /api/admin/honors/settings`（严格校验，非法值报业务错误）。
- 后台入口：荣誉证书页顶部「前台展示设置」，三张类型卡 + 环形转速滑杆（仅选环形时出现），保存后立即生效。
- 前台：**不提供类型切换和转速控制**，由 `frontend/src/stores/portfolio.ts` 的 `honorDisplay` 读取配置后自动渲染对应视图；配置接口失败时回退时间轴 + 60s。
- 三套视图与原型一致：
  - 时间轴：左右交错 + 滚动进入 + 中央进度线；
  - 荣誉墙：三列证书卡片墙 + 交错入场 + 悬停上浮；
  - 环形：JS 轨道布局（x/y/scale/opacity），自动旋转、鼠标移入暂停、点击灯箱放大。
- 首页荣誉区保持「精选预览」定位，不跟随展示类型变化：标题改为「荣誉与证书」，优先混排 2 条荣誉 + 2 张证书（不足时同类补齐），卡片使用 `CertThumb` 缩略图 + 类型标签 + 日期，点击整卡进入 `/honor`。
- 证书图目前统一用 `CertThumb.vue` 的占位样式；后续如接入真实扫描件，需要给 `honor` 增加图片字段并补后台上传。

### 3.10 博客列表分页（2026-11-02）

- 采用 A 方案:**后端分页 + 页码**,每页 10 篇。
- 第 1 页:`1 篇最新大卡 + 9 张网格卡`;第 2 页起不显示大卡,只显示 10 张网格卡。
- URL 同步:`/blog?page=2&category=Java&q=Redis`;刷新、前进/后退、分享都保留状态。
- 搜索 350ms 防抖;切分类或搜索时自动回到第 1 页。
- 后端:
  - `GET /api/v1/articles` 返回 `PageResult<ArticleListItem>`,列表项**不含 Markdown 正文**,避免大字段传输;
  - 新增 `GET /api/v1/articles/categories`,分类筛选不再依赖全量文章;
  - `keyword` 现在覆盖标题、摘要、标签;`size` 上限 50;
  - `/api/v1/articles/all` 保留但前台不再使用。
- 前台 store 不再在启动时拉取全部文章;`BlogView` 自行管理分页状态,接口失败时回退本地示例数据并做客户端分页。
- 后台文章列表仍是全量接口(数据量小),不在本次范围。

### 3.11 管理端账号体系（2026-11-02）

- 保持**单管理员**设计,不做多用户 / 角色权限;`sys_user` 表结构上支持多行,但没有用户管理入口。
- 后台新增「账号设置」页:
  - 修改昵称(1~30 字),顶栏昵称即时更新;
  - 修改密码(校验原密码,新密码 6~64 位,不能与原密码相同);
  - 修改密码成功后当前前端清除 token 并跳回登录页。
- 接口:`GET /api/admin/account`、`PUT /api/admin/account/profile`、`PUT /api/admin/account/password`,全部走 `/api/admin/**` 拦截器。
- 用户名不可修改;JWT 无状态,改密码不会让其它设备已签发的 token 立即失效(仅当前端退出登录)。
- 首次部署仍应把默认 `admin/admin123` 改掉。

### 3.12 博客二期（2026-11-02）

- **详情页**:
  - 头像使用 `profile.avatarImage`,无图回退文字 Logo;昵称使用站点名称;
  - 时间只显示一个:**发布日期与最后更新日期中较晚的那个**,不显示“创建于/更新于”字样;
  - tags 移到标题下方展示;阅读量仍是动态 PV(每次详情请求 +1),不做 UV 去重。
- **置顶**:
  - `article` 增加 `pinned`,全站只允许一篇;
  - 后台列表/编辑器均可置顶,置顶时自动取消其它文章;
  - 前台第 1 页大卡优先置顶文章,徽标为「置顶文章」;
  - 置顶/取消置顶不改变文章更新时间。
- **更新时间**:
  - `Article.updatedAt` 使用 `@TableField(fill = FieldFill.UPDATE)`,只在更新时填充;
  - 后台更新前清空客户端回传的 `createdAt / updatedAt / pinned`,由后端控制;
  - 阅读量 +1、置顶操作使用 `update(null, wrapper)`,不触发时间填充。
- **图片**:
  - 前台 `.md-body img` 与后台 `.md-preview img` 统一 `max-width:100%; height:auto`;不裁剪、不放大。
- **数据库升级**:
  - `ALTER TABLE article ADD COLUMN pinned TINYINT NOT NULL DEFAULT 0;`
  - 老文章 `updated_at` 为空时用 `publish_date` 回填;脚本 `server/sql/upgrade-2026-11-blog-footer.sql`。

### 3.13 页脚链接配置（2026-11-02）

- 配置存 `site_config.footer_links`(JSON),**不新建表**。
- 数据结构:分组 `title` + 链接 `label / url / icon(github|gitee|none)`,数组顺序即展示顺序。
- 后台新增独立「底部链接」页:
  - 自定义分组标题、链接标题、真实 URL;
  - 支持分组/链接上移下移、增删、图标选择;
  - 整组保存,最多 8 组、每组 12 条。
- 接口:
  - 公开:`GET /api/v1/site` 返回 `footerLinks`;
  - 后台:`GET/PUT /api/admin/site/footer-links`。
- 前台 `DefaultLayout` 改为读取 `footerLinks`;接口缺失/未配置时回退 `data/links.ts` 的默认链接。
- 原 `contact_github` 仅用于联系面板,页脚地址以后台配置为准。

---

## 4. 当前已知问题 / 风险清单（未经确认，供挑选）

> 这些是从代码里读出来的，不是用户已确认的 BUG 列表。修复前先确认优先级与期望行为。

**P0 级（生产可见）**

1. ~~`AdminLayout.vue` 的 `goFront()` 硬编码 `http://localhost:5173`~~ —— **已修复（2026-10-30）**：改为按 `BASE_URL` 推导前台地址，dev 下 5174 → 5173。
2. 默认管理员 `admin/admin123` 仍未强制修改；已提供「账号设置」页可改昵称/密码（2026-11-02），首次部署后应立即改掉。
3. 上传仅按**扩展名**白名单校验，且允许 `svg/ico`；SVG 可内嵌脚本，存在存储型 XSS 风险（配合 Markdown/HTML 直出）。
4. Markdown 渲染未做 HTML sanitize（后台预览与前台详情），同上。

**P1 级（功能/体验缺陷）**

5. MyBatis-Plus `updateById` 默认忽略 `null` 字段，导致"清空摘要/备注/描述"等操作可能保存不生效；封面/图片类目前靠空串规避，文本类未统一。
6. 文章/项目列表接口**无分页**，编辑页 `load()` 还是拉全量再 `find`；数据量增长后变慢。
7. 后台无统一错误提示规范：部分 `catch` 直接 `e.message`，网络异常时是 `Failed to fetch`。
8. 后台菜单/标题硬编码站点名「邓锦章的个人网站」，与站点配置 `name` 不同步。
9. 上传文件只增不删，`upload_file` 无引用计数/清理入口，长期会堆积孤儿文件。
10. `PUT /api/admin/skills` 全量删除重建，ID 每次变化；若前台或外部引用了 skill id 会失效（目前前台不引用，属潜在风险）。
11. 荣誉/教育/工作 `PUT` 不校验存在性，更新不存在的 ID 也返回成功。
12. 站点配置保存未做长度/格式校验（邮箱、URL、JSON），错误数据会直接进前台。

**P2 级（可维护性）**

13. `WebConfig` CORS `allowedOriginPatterns("*")` 全开；生产建议收敛到站点域名（当前同源部署其实不需要 CORS）。
14. 无自动化测试（`server/src/test` 为空），无 CI；改动靠手工回归。
15. **当前目录不是 git 仓库**，没有任何版本回退能力 —— 建议先 `git init` + 基线提交，再做后续改动。
16. 管理端无操作审计（谁在何时改了什么），单人站可接受，但误删无法追溯。
17. `seed.json` 与线上真实数据是两套来源，seed 改动只影响空库；【待确认】是否需要"示例数据重置"能力。

---

## 5. 本次工作待办（滚动更新）

| 编号 | 类型 | 内容 | 状态 |
|---|---|---|---|
| 1 | 需求 | 文章编辑器增加可视化工具栏（标题/加粗/代码块等），与项目编辑器统一 | ✅ 2026-10-30 |
| 2 | BUG | 技能图标页无数据（老库缺 `skill_icon` 表 / 无种子） | ✅ 2026-10-30，启动自愈 + 回填 |
| 3 | 需求 | 荣誉管理拆分为「荣誉 / 证书」，废弃「成果」 | ✅ 2026-10-30，含数据迁移与前台分组 |
| 4 | 视觉 | 登录页重做，去除纯色背景与模板感 | ✅ 2026-10-30 |
| 5 | 说明 | 「Logo 文字」字段的作用与保留原因 | ✅ 已写入 3.5，并在配置页加提示 |
| 6 | 视觉 | 后台整体浅色化 + 增加页面/卡片/悬停动效 | ✅ 2026-10-30 |
| 7 | 需求 | 荣誉页新增展示类型（时间轴/荣誉墙/环形）与环形转速配置，前台按配置渲染 | ✅ 2026-10-31 |
| 8 | 优化 | 博客列表改后端分页（10 篇/页）+ URL 状态 + 列表不含正文 | ✅ 2026-11-02 |
| 9 | 需求 | 后台新增「账号设置」：修改昵称 / 修改密码 | ✅ 2026-11-02 |
| 10 | 优化 | 博客二期：详情头像/时间/标签、图片自适应、单篇置顶 | ✅ 2026-11-02 |
| 11 | 需求 | 页脚链接改为后台可配置（分组/标题/URL/排序/图标） | ✅ 2026-11-02 |
| - | - | 等待下一批 BUG / 需求 | 待录入 |

---

## 6. 决策记录

| 日期 | 决策 | 备注 |
|---|---|---|
| 2026-10-30 | 建立本共识文档，作为跨会话唯一事实来源 | 基线来自代码通读，待用户补充前序口头共识 |
| 2026-10-30 | 本轮优先：后台已知 BUG 修复 + 后台功能需求优化 | 用户确认 |
| 2026-10-30 | 暂不建 git 仓库 | 【待确认】建议尽快初始化，避免改动无回退 |
| 2026-10-30 | 文章/项目编辑器共用 `MarkdownToolbar`，工具栏按选区生效 | 不再各写一套，也不引入富文本 |
| 2026-10-30 | 荣誉类型改为「荣誉 / 证书」，「成果」启动时归入「荣誉」 | 前台分组顺序固定：荣誉 → 证书；首页只展示荣誉 |
| 2026-10-30 | 技能图标改为启动自愈（建表 + 空表回填） | 兼容老 MySQL 库，不要求手工执行 SQL |
| 2026-10-30 | 登录页改为「编辑工作室」左右分栏风格 | 避免纯色、渐变光斑、居中玻璃卡片 |
| 2026-10-30 | 技能图标自愈 / 荣誉迁移已做回归 | 用 H2 文件库模拟老库：删空图标重启回填 16 个；`成果` 记录重启后变为 `荣誉` |
| 2026-10-30 | 文章支持 `.md` 导入，默认草稿并跳编辑器 | 解析器纯函数化；`siteUrl()` 统一前台地址，修复列表预览写死 localhost |
| 2026-10-30 | **取消 `.md` 导入功能**（用户认为标题/分类自动解析过于复杂） | 已移除导入入口、解析器与相关文档；`siteUrl()` 修复保留 |
| 2026-10-30 | 后台改为浅色系 + 轻量动效 | 白侧边栏、浅底光晕、路由/卡片/悬停动画；登录页同步浅色化 |
| 2026-10-30 | 登录页改为单背景 + 悬浮卡 + SVG 卡通角色 | 移除紫色/网格；角色含漂浮、眨眼、挥手、蒸汽、植物摆动等 CSS 动画 |
| 2026-10-31 | 荣誉页展示方式改为后台配置驱动 | `site_config` 新增 `honor_display_type` / `honor_ring_period`；前台三视图自动渲染，无前台控制项 |
| 2026-11-02 | 博客列表改为后端分页（A 方案） | 10 篇/页；第 1 页大卡；URL 同步；列表 DTO 去正文；keyword 支持标签 |
| 2026-11-02 | 后台品牌信息与站点配置同源 | 侧边栏 Logo / 副标题 / 顶栏头像读取 `/api/v1/site`，配置保存后即时同步 |
| 2026-11-02 | 保持单管理员，仅补昵称/密码修改 | 不做多用户与角色；改密后当前端退出重新登录 |
| 2026-11-02 | 博客置顶只允许一篇；时间只显示最新一天 | 置顶不改更新时间；PV 不做 UV；图片只做响应式 |
| 2026-11-02 | 页脚链接使用 site_config JSON + 独立页面 | 不建表；接口失败回退默认链接 |

---

## 7. 待用户补充的前序共识

> 以下问题代码里看不出来，需要你确认后写入上方对应章节：

1. 后台为什么最终选 hash 路由？是否有"以后要换 history"的打算？
2. 项目详情已经 Markdown 化，`description/highlights/responsibilities` 是**保留兼容**还是**计划废弃**？
3. 图片/文件上传是否有容量、清理、CDN 或对象存储的计划？
4. 是否需要「修改密码 / 账号信息」页面？（涉及 `sys_user` 与安全）
5. 前台是否允许 Markdown 内嵌 HTML？决定是否上 sanitize。
6. 内容删除策略：文章/项目软删是否符合预期？是否需要"回收站"？
7. 之前对话中是否有明确**否决过**的方案（例如富文本编辑器、分页、Element Plus 之外的 UI 库等）？
