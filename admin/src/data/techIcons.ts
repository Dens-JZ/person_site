/** 内置技能图标库（本地 /skills/*.svg，与前台共用同一目录资源） */
export interface TechIconDef {
  key: string
  name: string
}

export const TECH_ICONS: TechIconDef[] = [
  { key: 'java', name: 'Java' },
  { key: 'spring', name: 'Spring' },
  { key: 'mysql', name: 'MySQL' },
  { key: 'redis', name: 'Redis' },
  { key: 'rabbitmq', name: 'RabbitMQ' },
  { key: 'docker', name: 'Docker' },
  { key: 'nginx', name: 'Nginx' },
  { key: 'linux', name: 'Linux' },
  { key: 'ubuntu', name: 'Ubuntu' },
  { key: 'python', name: 'Python' },
  { key: 'vuejs', name: 'Vue3' },
  { key: 'typescript', name: 'TypeScript' },
  { key: 'javascript', name: 'JavaScript' },
  { key: 'nodejs', name: 'Node.js' },
  { key: 'git', name: 'Git' },
  { key: 'github', name: 'GitHub' },
  { key: 'kubernetes', name: 'Kubernetes' },
  { key: 'vitejs', name: 'Vite' },
  { key: 'maven', name: 'Maven' },
  { key: 'gradle', name: 'Gradle' },
  { key: 'hibernate', name: 'Hibernate' },
  { key: 'prometheus', name: 'Prometheus' },
  { key: 'grafana', name: 'Grafana' },
  { key: 'elasticsearch', name: 'Elasticsearch' },
  { key: 'intellij', name: 'IntelliJ IDEA' },
  { key: 'postman', name: 'Postman' },
  { key: 'html5', name: 'HTML5' },
  { key: 'css3', name: 'CSS3' },
  { key: 'sass', name: 'Sass' },
  { key: 'mongodb', name: 'MongoDB' },
  { key: 'postgresql', name: 'PostgreSQL' },
  { key: 'apachekafka', name: 'Kafka' },
  { key: 'nuxtjs', name: 'Nuxt3' },
  { key: 'jenkins', name: 'Jenkins' },
  { key: 'pandas', name: 'Pandas' },
  { key: 'numpy', name: 'NumPy' },
]

/** 图标 URL：内置 key → 相对站点 base 的 /skills/{key}.svg；/ 开头 → 上传的完整 URL */
export function techIconUrl(icon: string): string {
  if (icon.startsWith('/')) return icon
  // 后台部署在 /admin/ 子路径下，public 资源需带 base 前缀（dev 与生产一致）
  const base = import.meta.env.BASE_URL || '/'
  return `${base.endsWith('/') ? base : base + '/'}skills/${icon}.svg`
}
