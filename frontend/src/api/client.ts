/**
 * 统一 API 客户端：与后端统一响应格式 { code, message, data } 对齐
 */
export interface ApiResponse<T> {
  code: number
  message: string
  data: T
}

const BASE = (import.meta.env.VITE_API_BASE as string) || ''

function attach(init: RequestInit): RequestInit {
  // FormData（文件上传）时让浏览器自动生成 multipart boundary
  const isForm = typeof FormData !== 'undefined' && init?.body instanceof FormData
  const headers: Record<string, string> = {
    ...(isForm ? {} : { 'Content-Type': 'application/json' }),
    ...(init?.headers as any),
  }
  const token = localStorage.getItem('site_token')
  if (token) headers.Authorization = `Bearer ${token}`
  return { ...init, headers }
}

async function request<T>(path: string, init?: RequestInit): Promise<T> {
  const res = await fetch(BASE + path, attach(init))
  if (res.status === 401) {
    localStorage.removeItem('site_token')
    throw new Error('登录已失效，请重新登录')
  }
  const json = (await res.json()) as ApiResponse<T>
  if (json.code !== 0) {
    throw new Error(json.message || '请求失败')
  }
  return json.data
}

export const api = {
  get: <T>(path: string) => request<T>(path),
  post: <T>(path: string, body: unknown) =>
    request<T>(path, { method: 'POST', body: JSON.stringify(body) }),
  put: <T>(path: string, body: unknown) =>
    request<T>(path, { method: 'PUT', body: JSON.stringify(body) }),
  del: <T>(path: string) => request<T>(path, { method: 'DELETE' }),
}
