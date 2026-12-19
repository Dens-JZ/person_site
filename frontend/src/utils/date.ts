/**
 * 文章展示时间：取「发布日期」和「最后更新时间」中较晚的一个。
 * 后端未更新过时 updatedAt 为空，就直接显示发布日期。
 */
export function latestDate(publishDate?: string | null, updatedAt?: string | null): string {
  const publish = (publishDate ?? '').slice(0, 10)
  const updated = (updatedAt ?? '').slice(0, 10)
  if (!publish) return updated
  if (!updated) return publish
  return updated > publish ? updated : publish
}
