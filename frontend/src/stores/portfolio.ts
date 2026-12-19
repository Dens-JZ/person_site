/**
 * 全站数据 store（轻量版，不依赖 Pinia）：
 * - 启动时并行拉取后端公开接口
 * - 请求失败时回退到 src/data/portfolio.ts 的本地 mock（后端未启动也能预览）
 * - 数据结构与 M1 后端 API 对齐，页面代码零感知切换数据源
 */
import { ref } from 'vue'
import {
  type Education,
  type Honor,
  type Project,
  type SkillGroup,
  type SkillIcon,
  type WorkExperience,
  profile as mockProfile,
  skillGroups as mockSkillGroups,
  skillIcons as mockSkillIcons,
  projects as mockProjects,
  educationList as mockEducation,
  workList as mockWork,
  honors as mockHonors,
} from '@/data/portfolio'
import { api } from '@/api/client'
import { footerLinkGroups, type FooterLinkGroup } from '@/data/links'

export type ProfileModel = typeof mockProfile

export const profile = ref<ProfileModel>(mockProfile)
export const skillGroups = ref<SkillGroup[]>(mockSkillGroups)
export const skillIcons = ref<SkillIcon[]>(mockSkillIcons)
export const projects = ref<Project[]>(mockProjects)
export const educationList = ref<Education[]>(mockEducation)
export const workList = ref<WorkExperience[]>(mockWork)
export const honors = ref<Honor[]>(mockHonors)
/** 页脚外链，后台未配置时使用 data/links.ts 的默认值 */
export const footerLinks = ref<FooterLinkGroup[]>(footerLinkGroups)

export type HonorDisplayType = 'timeline' | 'grid' | 'ring'

export interface HonorDisplaySettings {
  displayType: HonorDisplayType
  ringPeriod: number
}

/** 荣誉页展示配置（由后台「荣誉证书 → 前台展示设置」控制） */
export const honorDisplay = ref<HonorDisplaySettings>({
  displayType: 'timeline',
  ringPeriod: 60,
})

const HONOR_DISPLAY_TYPES: HonorDisplayType[] = ['timeline', 'grid', 'ring']

function normalizeHonorDisplay(data?: { displayType?: string; ringPeriod?: number } | null): HonorDisplaySettings {
  const type = HONOR_DISPLAY_TYPES.includes(data?.displayType as HonorDisplayType)
    ? (data?.displayType as HonorDisplayType)
    : 'timeline'
  const period = Number(data?.ringPeriod)
  return {
    displayType: type,
    ringPeriod: Number.isFinite(period) && period >= 20 && period <= 180 ? period : 60,
  }
}

let started = false

export function loadPortfolio(): void {
  if (started) return
  started = true

  void (async () => {
    try {
      const [site, exp, projs, hs] = await Promise.all([
        api.get<any>('/api/v1/site'),
        api.get<any>('/api/v1/site/experiences'),
        api.get<Project[]>('/api/v1/projects'),
        api.get<any[]>('/api/v1/honors'),
      ])
      applySite(site)
      applyExperiences(exp)
      projects.value = projs ?? []
      honors.value = (hs ?? []).map(mapHonor)
    } catch (e) {
      console.warn('[portfolio] 后端接口不可达，已回退本地 mock 数据：', e)
    }
  })()

  // 展示配置单独请求：旧后端没有该接口时不影响其它数据加载
  loadHonorDisplay()
}

/** 单独刷新荣誉页展示配置（进入荣誉页时可再次调用，拿到后台最新设置） */
export function loadHonorDisplay(): void {
  void api
    .get<{ displayType?: string; ringPeriod?: number }>('/api/v1/honors/settings')
    .then((data) => {
      honorDisplay.value = normalizeHonorDisplay(data)
    })
    .catch(() => {
      /* 保持默认展示方式 */
    })
}

function applySite(site: {
  profile: Partial<ProfileModel> & { copyright?: string }
  skillGroups: SkillGroup[]
  skillIcons?: SkillIcon[]
  qrCodes?: { wechat?: string; douyin?: string; xiaohongshu?: string }
  footerLinks?: FooterLinkGroup[]
}) {
  const p = site?.profile
  if (!p) return
  profile.value = {
    ...mockProfile,
    ...p,
    contact: { ...mockProfile.contact, ...(p.contact ?? {}) },
    qrCodes: { ...mockProfile.qrCodes, ...(site.qrCodes ?? {}) },
    copyright: (p.copyright ?? mockProfile.copyright).replace('{year}', String(new Date().getFullYear())),
  }
  if (Array.isArray(site.skillGroups) && site.skillGroups.length) {
    skillGroups.value = site.skillGroups
  }
  if (Array.isArray(site.skillIcons) && site.skillIcons.length) {
    skillIcons.value = site.skillIcons
  }
  if (Array.isArray(site.footerLinks)) {
    footerLinks.value = site.footerLinks
  }
}

function applyExperiences(exp: { education: Education[]; work: WorkExperience[] }) {
  if (Array.isArray(exp?.education)) educationList.value = exp.education
  if (Array.isArray(exp?.work)) workList.value = exp.work
}

function mapHonor(h: {
  title: string
  level: string
  dateLabel?: string
  description: string
}): Honor {
  return {
    title: h.title,
    level: (h.level as Honor['level']) ?? '荣誉',
    date: h.dateLabel ?? '',
    description: h.description ?? '',
  }
}
