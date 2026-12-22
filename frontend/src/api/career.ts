import { api } from '@/api/client'
import type { CareerMap } from '@/types/career'

/** 公开只读：获取所有职业规划脑图 */
export function fetchCareerMaps(): Promise<CareerMap[]> {
  return api.get<CareerMap[]>('/api/career/maps')
}

/** 验真当前 localStorage 中的 site_token 是否为有效站长 JWT */
export async function verifyOwnerToken(): Promise<boolean> {
  const token = localStorage.getItem('site_token')
  if (!token) return false
  try {
    await api.get<{ uid: number; username: string }>('/api/auth/me')
    return true
  } catch {
    return false
  }
}

/** 站长专属：创建新目标脑图 */
export function createCareerMap(payload: Partial<CareerMap>): Promise<CareerMap> {
  return api.post<CareerMap>('/api/admin/career/maps', payload)
}

/** 站长专属：更新/保存整张脑图 */
export function updateCareerMap(id: string, payload: Partial<CareerMap>): Promise<CareerMap> {
  return api.put<CareerMap>(`/api/admin/career/maps/${id}`, payload)
}

/** 站长专属：删除目标脑图 */
export function deleteCareerMap(id: string): Promise<void> {
  return api.del<void>(`/api/admin/career/maps/${id}`)
}

/** 站长专属：上传徽章图标（PNG / SVG / WebP 等，复用后端 /api/admin/upload） */
export async function uploadBadgeImage(file: File): Promise<string> {
  const form = new FormData()
  form.append('file', file)
  const token = localStorage.getItem('site_token')
  const headers: Record<string, string> = {}
  if (token) headers.Authorization = `Bearer ${token}`
  const BASE = (import.meta.env.VITE_API_BASE as string) || ''
  const res = await fetch(`${BASE}/api/admin/upload`, {
    method: 'POST',
    headers,
    body: form,
  })
  if (res.status === 401) {
    localStorage.removeItem('site_token')
    throw new Error('登录已失效，请重新登录后台')
  }
  const json = await res.json()
  if (json.code !== 0 || !json.data?.url) {
    throw new Error(json.message || '上传失败')
  }
  return json.data.url as string
}
