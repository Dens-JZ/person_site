/** 站点内容模型：与后端 API 返回结构对齐 */

export interface Article {
  id: string
  title: string
  summary: string | null
  content: string | null
  category: string | null
  tags: string[] | null
  cover?: string | null
  viewCount?: number | null
  status: 'published' | 'draft' | string
  pinned?: boolean | null
  publishDate?: string | null
  createdAt?: string
  updatedAt?: string
}

export interface Project {
  id: string
  name: string
  category: string | null
  period: string | null
  role: string | null
  company: string | null
  summary: string | null
  description: string | null
  /** Markdown 正文（文档化编辑） */
  content?: string | null
  /** 卡片封面图 URL */
  cover?: string | null
  highlights: string[] | null
  responsibilities: string[] | null
  techStack: string[] | null
  featured?: boolean | null
  sortOrder?: number
}

/** 技能图标（前台技术栈滚动流） */
export interface SkillIcon {
  id: string
  name: string
  icon: string
  sortOrder?: number
  enabled?: boolean
}

export interface Honor {
  id: string
  title: string
  level: '荣誉' | '证书' | string
  dateLabel?: string
  description?: string
  sortOrder?: number
}

export interface Education {
  id: string
  school: string
  degree?: string
  major?: string
  period?: string
  note?: string
  sortOrder?: number
}

export interface WorkExperience {
  id: string
  company: string
  role?: string
  period?: string
  description?: string
  sortOrder?: number
}

export interface SkillGroup {
  name: string
  items: string[]
}
