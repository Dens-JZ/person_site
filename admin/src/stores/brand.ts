import { ref } from 'vue'
import { api } from '@/api/client'

/**
 * 后台品牌信息：与前台站点配置保持同源。
 * 登录页之外的后台布局（侧边栏 Logo、顶栏用户头像）都从这里取。
 */
export interface AdminBrand {
  name: string
  logoText: string
  logoImage: string
  avatarImage: string
}

export const adminBrand = ref<AdminBrand>({
  name: '个人站点',
  logoText: 'P',
  logoImage: '',
  avatarImage: '',
})

export async function loadAdminBrand(): Promise<void> {
  try {
    const site = await api.get<any>('/api/v1/site')
    const p = site?.profile
    if (!p) return
    adminBrand.value = {
      name: p.name || adminBrand.value.name,
      logoText: p.logoText || 'D',
      logoImage: p.logoImage || '',
      avatarImage: p.avatarImage || '',
    }
  } catch {
    /* 接口不可达时保留默认品牌 */
  }
}

/** 站点配置保存成功后立即同步到后台布局，无需刷新 */
export function applyAdminBrand(patch: Partial<AdminBrand>): void {
  adminBrand.value = { ...adminBrand.value, ...patch }
}
