/**
 * 本地兜底示例数据层 —— 当后端 API 不可达时，前台自动回退到此数据，方便纯前端预览。
 */

export interface SkillGroup {
  name: string
  icon: string
  items: string[]
}

export interface Project {
  id: string
  name: string
  role: string
  period: string
  company?: string
  summary: string
  description: string
  /** Markdown 正文（后台文档化编辑） */
  content?: string
  /** 卡片封面图 URL */
  cover?: string
  responsibilities: string[]
  techStack: string[]
  category: string
  highlights?: string[]
  featured?: boolean
  sortOrder?: number
}

/** 技能图标（技术栈滚动流） */
export interface SkillIcon {
  id: string
  name: string
  icon: string
  sortOrder?: number
  enabled?: boolean
}

/** 内置图标 key（如 java）解析为本地路径；/ 开头视为完整 URL（上传的自定义图标） */
export function techIconUrl(icon: string): string {
  return icon.startsWith('/') ? icon : `/skills/${icon}.svg`
}

export interface WorkExperience {
  company: string
  role: string
  period: string
  description: string
}

export interface Education {
  school: string
  degree: string
  period: string
  major: string
  note?: string
}

export interface Honor {
  title: string
  date: string
  description: string
  level: '荣誉' | '证书'
}

export interface Article {
  id: string
  title: string
  category: string
  tags: string[]
  date: string
  views: number
  summary: string
  content: string
  /** 最后更新时间（后端只在编辑后写入） */
  updatedAt?: string
  /** 是否置顶 */
  pinned?: boolean
}

export const profile = {
  name: 'Alex Chen',
  logoText: 'P',
  /** 站点 Logo 图片（后台站点配置上传，空则回退文字徽章） */
  logoImage: '',
  /** 个人头像（后台站点配置上传，空则回退文字徽章） */
  avatarImage: '',
  motto: 'Code with clarity, build for scale.',
  typing: ['全栈开发工程师', '微服务架构实践者', 'AI 应用开发者', '开源爱好者'],
  intro:
    '具备多年全栈与分布式系统研发经验，熟悉 Spring Boot / Spring Cloud 微服务生态、MySQL / Redis 性能优化，以及 Vue3 + TypeScript 现代前端工程化。热衷于技术写作、架构总结与 AI 智能体工程落地。',
  contact: {
    email: 'hello@example.com',
    phone: '13800000000',
    github: 'https://github.com/example',
    location: '中国 · 示例城市',
  },
  /** 扫码联系二维码（后台上传，空字符串表示未上传） */
  qrCodes: {
    wechat: '',
    douyin: '',
    xiaohongshu: '',
  },
  copyright: `© 2020 - ${new Date().getFullYear()} Alex Chen ALL RIGHTS RESERVED`,
  beian: '京ICP备00000000号',
  /** 公安备案号（后台可配置，空则页脚不显示） */
  beianPolice: '',
}

export const skillGroups: SkillGroup[] = [
  {
    name: '语言 & 基础',
    icon: 'breaker',
    items: ['Java', 'JVM 原理', '并发编程', '设计模式', 'TypeScript', 'Vue3', 'Node.js', 'Vite'],
  },
  {
    name: '框架 & 微服务',
    icon: 'grid',
    items: ['Spring Boot', 'Spring Cloud', 'Nacos', 'OpenFeign', 'Gateway', 'MyBatis-Plus'],
  },
  {
    name: '数据存储',
    icon: 'coin',
    items: ['MySQL 调优', 'Redis', 'Redisson', '分布式锁', '缓存架构'],
  },
  {
    name: '中间件 & 运维',
    icon: 'setting',
    items: ['RabbitMQ', 'XXL-Job', 'Docker', 'Docker Compose', 'Linux', 'Nginx'],
  },
  {
    name: 'AI & 工程化',
    icon: 'magic',
    items: ['多智能体编排', 'Prompt 工程', 'MCP 集成', 'Python', '自动化工作流'],
  },
]

/** 技能图标滚动流（mock 仅在后端不可达时兜底） */
export const skillIcons: SkillIcon[] = [
  { id: 'sicon-java', name: 'Java', icon: 'java' },
  { id: 'sicon-spring', name: 'Spring', icon: 'spring' },
  { id: 'sicon-mysql', name: 'MySQL', icon: 'mysql' },
  { id: 'sicon-redis', name: 'Redis', icon: 'redis' },
  { id: 'sicon-rabbitmq', name: 'RabbitMQ', icon: 'rabbitmq' },
  { id: 'sicon-docker', name: 'Docker', icon: 'docker' },
  { id: 'sicon-linux', name: 'Linux', icon: 'linux' },
  { id: 'sicon-nginx', name: 'Nginx', icon: 'nginx' },
  { id: 'sicon-python', name: 'Python', icon: 'python' },
  { id: 'sicon-vuejs', name: 'Vue3', icon: 'vuejs' },
  { id: 'sicon-typescript', name: 'TypeScript', icon: 'typescript' },
  { id: 'sicon-nodejs', name: 'Node.js', icon: 'nodejs' },
  { id: 'sicon-git', name: 'Git', icon: 'git' },
  { id: 'sicon-kubernetes', name: 'Kubernetes', icon: 'kubernetes' },
  { id: 'sicon-vitejs', name: 'Vite', icon: 'vitejs' },
  { id: 'sicon-intellij', name: 'IntelliJ IDEA', icon: 'intellij' },
]

export const projects: Project[] = [
  {
    id: 'demo-agent-flow',
    name: '企业级多智能体自动化工作流',
    role: '架构设计与核心开发',
    period: '2025.03 - 至今',
    company: '示例云计算科技有限公司',
    category: 'AI 智能体',
    summary:
      '基于多智能体编排与标准化 SOP，打通数据采集、多表核对、审批门禁与定时推送全链路。',
    description:
      '面向企业内部高频数据汇总与核对场景，采用「主控 Agent + 专业角色 Agent」协作模式，将原本依赖人工跨表核对的复杂流程改造为配置驱动的自动化流水线。',
    responsibilities: [
      '流程建模与多智能体编排：将长链路业务拆解为多个强依赖阶段，通过统一状态机控制阶段流转与异常回滚。',
      '工具工程化与配置驱动：沉淀标准化脚本与 JSON/YAML 映射配置，新增业务单元无需改动核心代码。',
      '稳定性与容错：引入写后回读校验、幂等去重与文件锁互斥，异常条目自动隔离并生成核对清单。',
    ],
    techStack: ['Python', '多智能体编排', 'MCP', '定时调度', '自动化脚本'],
    highlights: ['0-1 落地', '配置驱动', '断点续跑'],
  },
  {
    id: 'demo-cloud-mid',
    name: '分布式业务中台系统',
    role: '后端核心研发',
    period: '2024.06 - 至今',
    company: '示例云计算科技有限公司',
    category: '微服务后端',
    summary:
      '面向多业务线的统一中台，提供用户中心、合同结算、消息通知与第三方集成能力。',
    description:
      '基于 Spring Cloud 构建的多租户/多子平台业务中台，抽象通用认证、组织架构、异步导出与分布式锁幂等框架，支撑多条业务线快速接入。',
    responsibilities: [
      '多级组织模型重构：统一核心业务表维度与 Feign 契约，提供平滑兼容过渡与降级 Fallback。',
      '分布式幂等与并发控制：基于 Redisson 分布式锁与状态机拦截回调及定时任务并发重入。',
      '异步导出与统计：采用 @Async + 对象存储实现大批量报表异步生成与状态回写。',
    ],
    techStack: ['Spring Boot', 'Spring Cloud', 'Nacos', 'OpenFeign', 'MyBatis-Plus', 'MySQL', 'Redis', 'Redisson', 'RabbitMQ'],
    highlights: ['分布式幂等', '多维统计', '异步导出'],
  },
  {
    id: 'demo-person-site',
    name: '全栈个人网站与内容管理系统',
    role: '独立全栈开发',
    period: '2024.01 - 2024.05',
    company: '开源个人项目',
    category: '全栈开发',
    summary:
      '前后端分离的个人作品集与技术博客系统，包含前台展示站、Markdown 管理后台与 Spring Boot 后端。',
    description:
      '独立设计并实现的开源个人主页系统：前台支持响应式布局、技术栈滚动墙、项目展示、博客分页与荣誉三视图；后台支持实时分栏 Markdown 编辑、图片上传与站点全局配置。',
    responsibilities: [
      '前台基于 Vue3 + TypeScript + Vite 构建，支持后端不可达时自动回退本地示例数据。',
      '后台集成共享 Markdown 工具栏、代码高亮、粘贴上传截图与全站动态配置。',
      '后端基于 Spring Boot 3 + MyBatis-Plus + JWT，支持 H2 零配置开发与 MySQL 生产部署。',
    ],
    techStack: ['Vue3', 'TypeScript', 'Element Plus', 'Spring Boot', 'MyBatis-Plus', 'MySQL', 'Docker', 'Nginx'],
    highlights: ['前后端分离', 'Markdown 工作台', 'Docker 一键部署'],
  },
]

export const educationList: Education[] = [
  {
    school: '示例理工大学',
    degree: '本科',
    period: '2018.09 - 2022.06',
    major: '软件工程',
    note: '主修数据结构与算法、计算机组成原理、计算机网络、操作系统、软件工程与 Java 企业级开发。',
  },
]

export const workList: WorkExperience[] = [
  {
    company: '示例云计算科技有限公司',
    role: '高级后端研发 / AI 应用工程师',
    period: '2024.06 - 至今',
    description: '负责核心业务中台架构演进、高并发接口治理以及企业级 AI 智能体工作流落地。',
  },
  {
    company: '示例数字医疗科技公司',
    role: 'Java 研发工程师',
    period: '2022.07 - 2024.05',
    description: '负责分布式业务系统与供应链模块服务端研发，参与接口性能优化与容器化交付。',
  },
]

export const honors: Honor[] = [
  {
    title: '年度优秀技术贡献奖',
    date: '2025 年度',
    description: '主导核心服务异步化与缓存重构，将关键链路平均响应耗时降低 80% 以上。',
    level: '荣誉',
  },
  {
    title: '优秀技术文档与分享奖',
    date: '2024 年度',
    description: '累计输出多篇高质量架构复盘与开发规范文档，在团队内推广落地。',
    level: '荣誉',
  },
  {
    title: '软件设计师（中级）',
    date: '2023.11',
    description: '全国计算机技术与软件专业技术资格（水平）考试中级证书。',
    level: '证书',
  },
  {
    title: '大学英语六级（CET-6）',
    date: '2021.06',
    description: '具备良好的英文技术文档阅读与检索能力。',
    level: '证书',
  },
]

export const articles: Article[] = [
  {
    id: 'demo-multi-agent',
    title: '多智能体工作流工程化实践：如何避免长链路失控',
    category: 'AI 智能体',
    tags: ['AI', '多智能体', 'Workflow', '工程化'],
    date: '2026-08-20',
    views: 520,
    summary:
      '分享在强流程业务中，如何将单一复杂 Prompt 拆解为主控 + 专业角色的多智能体协作流水线，并通过配置驱动与写后校验保证稳定性。',
    content: `## 为什么要拆成多智能体

当业务流程包含多个强依赖阶段时，单一巨型 Prompt 很容易在中间环节丢失约束。
拆分成 **主控 Agent + 专业角色** 后，每个阶段职责单一、输入输出明确，更容易测试与排障。

## 工程化要点

- **配置驱动**：业务映射落入配置文件，新增规则不改代码；
- **写后回读**：杜绝“接口返回成功但数据未落库”的静默异常；
- **断点续跑**：分段执行与幂等去重，支持失败后局部重试。

## 小结

智能体落地的核心在于：业务 SOP 拆解 + 工程化兜底。`,
  },
  {
    id: 'demo-redisson-idempotent',
    title: 'Redisson 分布式锁 + 状态机：高并发回调幂等实践',
    category: '分布式',
    tags: ['Redis', 'Redisson', '幂等'],
    date: '2026-06-15',
    views: 340,
    summary:
      '在第三方回调与定时任务并发触发的场景下，如何以业务单号为锁粒度，结合锁内状态校验防止重复处理。',
    content: `## 背景

第三方异步回调与本地补偿定时任务可能同时命中同一笔业务单据，若缺乏并发控制，极易产生重复写入。

## 方案设计

核心原则：**以业务单号为锁粒度，锁内做状态二次校验**。

\`\`\`java
String lockKey = "biz:lock:" + bizNo;
RLock lock = redisson.getLock(lockKey);
try {
    if (lock.tryLock(3, 30, TimeUnit.SECONDS)) {
        // 1. 锁内查询最新状态，已处理直接返回
        // 2. 唯一业务号防重校验
        // 3. 执行核心业务并落库
        doProcess(bizNo);
    }
} finally {
    if (lock.isHeldByCurrentThread()) {
        lock.unlock();
    }
}
\`\`\`

## 小结

幂等需要「唯一业务 ID + 分布式锁 + 状态机」组合保障。`,
  },
  {
    id: 'demo-threadpool-opt',
    title: 'ThreadPoolExecutor + CountDownLatch：批量解析耗时从秒级降至毫秒级',
    category: '并发编程',
    tags: ['Java', '多线程', '性能优化'],
    date: '2025-11-03',
    views: 418,
    summary:
      '通过有界线程池与 CountDownLatch 编排批量子任务，在保证超时可控与异常隔离的前提下大幅降低接口耗时。',
    content: `## 问题

单笔请求需要解析上百条明细时，串行调用会导致整体响应达到秒级，高峰期容易触发网关超时。

## 优化思路

\`\`\`java
CountDownLatch latch = new CountDownLatch(items.size());
for (Item item : items) {
    executor.execute(() -> parseOne(item, latch));
}
latch.await(3, TimeUnit.SECONDS);
\`\`\`

关键点：
1. **有界线程池**：防止突发流量耗尽系统资源；
2. **超时控制**：单条失败记录补偿队列，不阻塞主链路；
3. **幂等兜底**：结合唯一业务键避免重试引起脏数据。`,
  },
]
