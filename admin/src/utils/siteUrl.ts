/** 站点前台地址：生产取 /admin/ 的上一级；本地 dev 从 5174 指向 5173 */

export function siteUrl(path = ''): string {
  const root = import.meta.env.BASE_URL.replace(/\/admin\/?$/, '/')
  const url = new URL(root, window.location.origin)
  if (import.meta.env.DEV && url.port === '5174') url.port = '5173'
  return new URL(String(path).replace(/^\/+/, ''), url).href
}
