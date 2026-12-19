/**
 * 管理端 API 客户端：统一响应 { code, message, data }，
 * token 存 localStorage('site_token')，401 自动回登录页
 */
export interface ApiResponse<T> {
  code: number
  message: string
  data: T
}

const BASE = (import.meta.env.VITE_API_BASE as string) || ''

export const auth = {
  token: () => localStorage.getItem('site_token') ?? '',
  save(token: string, name: string) {
    localStorage.setItem('site_token', token)
    localStorage.setItem('site_user_name', name)
  },
  saveName(name: string) {
    localStorage.setItem('site_user_name', name)
  },
  name: () => localStorage.getItem('site_user_name') ?? '',
  clear() {
    localStorage.removeItem('site_token')
    localStorage.removeItem('site_user_name')
  },
}

export class ApiError extends Error {
  readonly status: number
  readonly code: number
  constructor(message: string, status = 0, code = 0) {
    super(message)
    this.status = status
    this.code = code
  }
}

async function request<T>(path: string, init?: RequestInit): Promise<T> {
  // FormData（文件上传）必须让浏览器自动生成 multipart boundary，不能手动设 Content-Type
  const isForm = typeof FormData !== 'undefined' && init?.body instanceof FormData
  const headers: Record<string, string> = {
    ...(isForm ? {} : { 'Content-Type': 'application/json' }),
    ...(init?.headers as any),
  }
  const token = auth.token()
  if (token) headers.Authorization = `Bearer ${token}`

  const res = await fetch(BASE + path, { ...init, headers })
  if (res.status === 401) {
    auth.clear()
    const msg = await res.json().catch(() => null)
    // 管理端为 hash 路由（部署于 /admin/ 子路径），跳登录需带 #
    window.location.hash = '#/login'
    throw new ApiError(msg?.message ?? '登录已失效', 401, 401)
  }
  const json = (await res.json()) as ApiResponse<T>
  if (json.code !== 0) {
    throw new ApiError(json.message || '请求失败', res.status, json.code)
  }
  return json.data
}

function formDataBody(form: FormData): RequestInit {
  return { method: 'POST', body: form }
}

export const api = {
  get: <T>(path: string) => request<T>(path),
  post: <T>(path: string, body: unknown) => request<T>(path, { method: 'POST', body: JSON.stringify(body) }),
  postForm: <T>(path: string, form: FormData) => request<T>(path, formDataBody(form)),
  put: <T>(path: string, body: unknown) => request<T>(path, { method: 'PUT', body: JSON.stringify(body) }),
  del: <T>(path: string) => request<T>(path, { method: 'DELETE' }),
}
