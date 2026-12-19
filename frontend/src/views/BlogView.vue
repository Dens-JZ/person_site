<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import PageHead from '@/components/PageHead.vue'
import { Search } from '@element-plus/icons-vue'
import { api } from '@/api/client'
import { articles as mockArticles, type Article } from '@/data/portfolio'
import { latestDate } from '@/utils/date'

interface ApiArticle {
  id: string
  title: string
  summary?: string | null
  category?: string | null
  tags?: string[] | null
  cover?: string | null
  viewCount?: number | null
  publishDate?: string | null
  updatedAt?: string | null
  pinned?: boolean | null
}

interface PageResult<T> {
  list: T[]
  total: number
  page: number
  size: number
}

const PAGE_SIZE = 10

const route = useRoute()
const router = useRouter()

const asString = (value: unknown): string => {
  if (typeof value === 'string') return value
  if (Array.isArray(value) && value.length) return String(value[0])
  return ''
}

const page = computed(() => {
  const n = Number(asString(route.query.page))
  return Number.isFinite(n) && n > 0 ? Math.floor(n) : 1
})
const category = computed(() => asString(route.query.category))
const keywordQuery = computed(() => asString(route.query.q))

const keyword = ref(keywordQuery.value)
const categories = ref<string[]>([])
const list = ref<Article[]>([])
const total = ref(0)
const loading = ref(false)

const catOptions = computed(() => {
  const result = ['全部', ...categories.value]
  if (category.value && !result.includes(category.value)) result.push(category.value)
  return result
})
const currentCat = computed(() => category.value || '全部')

const latest = computed(() => (page.value === 1 ? list.value[0] : undefined))
const rest = computed(() => (page.value === 1 ? list.value.slice(1) : list.value))

const formatDate = (d?: string) => {
  if (!d) return '未标注日期'
  const dt = new Date(d)
  if (Number.isNaN(dt.getTime())) return d
  return `${dt.getFullYear()}年${dt.getMonth() + 1}月${dt.getDate()}日`
}

/** 列表统一展示“发布日期 / 最后更新日期”里较晚的那个 */
const displayDate = (a: Article) => formatDate(latestDate(a.date, a.updatedAt))

const mapApiArticle = (a: ApiArticle): Article => ({
  id: a.id,
  title: a.title,
  summary: a.summary ?? '',
  content: '',
  category: a.category ?? '',
  tags: a.tags ?? [],
  date: a.publishDate ?? '',
  views: a.viewCount ?? 0,
  updatedAt: a.updatedAt ?? undefined,
  pinned: Boolean(a.pinned),
})

function filterMock(cat: string, kw: string): Article[] {
  const lower = kw.toLowerCase()
  return mockArticles
    .filter((a) => !cat || a.category === cat)
    .filter((a) => !lower || (a.title + a.summary + a.tags.join()).toLowerCase().includes(lower))
    .slice()
    .sort((a, b) => b.date.localeCompare(a.date))
}

let requestSeq = 0
async function fetchPage() {
  const seq = ++requestSeq
  const p = page.value
  const cat = category.value
  const kw = keywordQuery.value
  loading.value = true
  try {
    const params = new URLSearchParams({ page: String(p), size: String(PAGE_SIZE) })
    if (cat) params.set('category', cat)
    if (kw) params.set('keyword', kw)
    const data = await api.get<PageResult<ApiArticle>>(`/api/v1/articles?${params.toString()}`)
    if (seq !== requestSeq) return
    list.value = (data.list ?? []).map(mapApiArticle)
    total.value = data.total ?? 0
    // URL 里带了越界页码时回到第一页
    if (p > 1 && total.value > 0 && (p - 1) * PAGE_SIZE >= total.value) {
      setQuery({ page: undefined })
    }
  } catch (e) {
    if (seq !== requestSeq) return
    const fallback = filterMock(cat, kw)
    list.value = fallback.slice((p - 1) * PAGE_SIZE, p * PAGE_SIZE)
    total.value = fallback.length
    console.warn('[blog] 分页接口不可达，已回退本地示例数据：', e)
  } finally {
    if (seq === requestSeq) loading.value = false
  }
}

async function loadCategories() {
  try {
    const data = await api.get<string[]>('/api/v1/articles/categories')
    categories.value = Array.isArray(data) ? data : []
  } catch {
    categories.value = [...new Set(mockArticles.map((a) => a.category).filter(Boolean))]
  }
}

function queryOf(source: Record<string, unknown>): Record<string, string> {
  const q: Record<string, string> = {}
  Object.entries(source).forEach(([k, v]) => {
    const value = asString(v)
    if (value) q[k] = value
  })
  return q
}

function setQuery(patch: Record<string, string | undefined>) {
  const merged: Record<string, unknown> = { ...route.query, ...patch }
  Object.keys(merged).forEach((k) => {
    if (merged[k] === undefined || merged[k] === null || merged[k] === '') delete merged[k]
  })
  const next = queryOf(merged)
  const current = queryOf(route.query)
  if (JSON.stringify(next) === JSON.stringify(current)) return
  void router.replace({ path: '/blog', query: next })
}

function selectCategory(c: string) {
  setQuery({ category: c === '全部' ? undefined : c, page: undefined })
}

function goPage(p: number) {
  setQuery({ page: p > 1 ? String(p) : undefined })
}

let searchTimer = 0
watch(keywordQuery, (v) => {
  if (keyword.value !== v) keyword.value = v
})
watch(keyword, (v) => {
  if (v === keywordQuery.value) return
  window.clearTimeout(searchTimer)
  searchTimer = window.setTimeout(() => {
    setQuery({ q: v.trim() || undefined, page: undefined })
  }, 350)
})

watch([page, category, keywordQuery], fetchPage, { immediate: true })

onMounted(() => {
  void loadCategories()
})

onBeforeUnmount(() => {
  window.clearTimeout(searchTimer)
  requestSeq++
})
</script>

<template>
  <div class="section">
    <div class="page-container">
      <PageHead title="技术博客" subtitle="记录踩过的坑与悟出的理" />

      <div class="filter-bar">
        <div class="cats">
          <span
            v-for="c in catOptions"
            :key="c"
            class="cat-chip"
            :class="{ active: currentCat === c }"
            @click="selectCategory(c)"
          >
            {{ c }}
          </span>
        </div>
        <el-input v-model="keyword" class="search-input" placeholder="搜索标题 / 摘要 / 标签..." :prefix-icon="Search" clearable />
      </div>

      <div class="list-meta">
        <span v-if="total">共 {{ total }} 篇文章<template v-if="keywordQuery"> · 搜索「{{ keywordQuery }}」</template></span>
        <span v-else-if="!loading">暂无文章</span>
        <span v-if="page > 1"> · 第 {{ page }} 页</span>
      </div>

      <div v-loading="loading" class="blog-content">
        <!-- 第一页：焦点文章 -->
        <div v-if="latest" class="featured card card-hover" @click="router.push(`/blog/${latest.id}`)">
          <div class="featured-left">
            <span class="featured-badge">{{ latest.pinned ? '📌 置顶文章' : '📌 最新文章' }}</span>
            <h2>{{ latest.title }}</h2>
            <p>{{ latest.summary }}</p>
            <div class="featured-meta">
              <el-tag v-for="t in latest.tags" :key="t" size="small" effect="plain" round>{{ t }}</el-tag>
              <span class="meta-text">{{ displayDate(latest) }} · {{ latest.views }} 次阅读</span>
            </div>
          </div>
          <div class="featured-art">{{ latest.category }}</div>
        </div>

        <!-- 其余文章 -->
        <el-row :gutter="22">
          <el-col v-for="a in rest" :key="a.id" :xs="24" :md="8">
            <div class="blog-card card card-hover" @click="router.push(`/blog/${a.id}`)">
              <div class="blog-top">
                <el-tag size="small" effect="dark" round>{{ a.category }}</el-tag>
                <span class="date">{{ displayDate(a) }}</span>
              </div>
              <h3>{{ a.title }}</h3>
              <p class="summary">{{ a.summary }}</p>
              <div class="blog-foot">
                <div class="tags">
                  <span v-for="t in a.tags" :key="t"># {{ t }}</span>
                </div>
                <span class="views">👁 {{ a.views }}</span>
              </div>
            </div>
          </el-col>
        </el-row>

        <el-empty v-if="!loading && !list.length" description="没有找到匹配的文章" />
      </div>

      <div v-if="total > PAGE_SIZE" class="pager">
        <el-pagination
          background
          layout="prev, pager, next, total"
          :total="total"
          :page-size="PAGE_SIZE"
          :current-page="page"
          :pager-count="5"
          @current-change="goPage"
        />
      </div>
    </div>
  </div>
</template>

<style scoped>
.filter-bar {
  display: flex;
  align-items: center;
  gap: 18px;
  margin-bottom: 14px;
  flex-wrap: wrap;
}

.cats {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
  flex: 1;
}

.cat-chip {
  padding: 6px 16px;
  border-radius: 18px;
  font-size: 13.5px;
  cursor: pointer;
  background: #fff;
  border: 1px solid var(--border);
  transition: all 0.15s;
  user-select: none;
}

.cat-chip:hover {
  border-color: var(--primary-light);
  color: var(--primary);
}

.cat-chip.active {
  background: var(--primary);
  border-color: var(--primary);
  color: #fff;
}

.search-input {
  width: 260px;
}

.list-meta {
  min-height: 22px;
  margin-bottom: 14px;
  color: var(--text-sub);
  font-size: 12.5px;
}

.blog-content {
  min-height: 240px;
}

.featured {
  display: flex;
  margin-bottom: 22px;
  cursor: pointer;
  overflow: hidden;
}

.featured-left {
  flex: 1;
  padding: 28px 30px;
  min-width: 0;
}

.featured-badge {
  display: inline-block;
  font-size: 12px;
  color: var(--primary);
  background: #eff6ff;
  padding: 3px 12px;
  border-radius: 14px;
  margin-bottom: 12px;
}

.featured-left h2 {
  margin: 0 0 10px;
  font-size: 22px;
  line-height: 1.4;
}

.featured-left p {
  color: var(--text-sub);
  font-size: 13.5px;
  line-height: 1.75;
  margin: 0 0 14px;
}

.featured-meta {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}

.meta-text {
  color: var(--text-sub);
  font-size: 12.5px;
  margin-left: 4px;
}

.featured-art {
  width: 170px;
  flex-shrink: 0;
  background: linear-gradient(135deg, #0891b2, #4f46e5);
  color: rgba(255, 255, 255, 0.92);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 20px;
  font-weight: 700;
  letter-spacing: 3px;
  writing-mode: vertical-lr;
}

.blog-card {
  padding: 20px 22px;
  margin-bottom: 22px;
  cursor: pointer;
  height: calc(100% - 22px);
}

.blog-top {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
}

.date {
  color: var(--text-sub);
  font-size: 12.5px;
}

.blog-card h3 {
  margin: 0 0 8px;
  font-size: 16px;
  line-height: 1.45;
}

.summary {
  color: var(--text-sub);
  font-size: 13px;
  line-height: 1.7;
  margin: 0 0 14px;
  display: -webkit-box;
  -webkit-line-clamp: 3;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.blog-foot {
  display: flex;
  justify-content: space-between;
  align-items: center;
  border-top: 1px dashed var(--border);
  padding-top: 12px;
}

.tags {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
}

.tags span {
  font-size: 12px;
  color: var(--primary);
}

.views {
  color: var(--text-sub);
  font-size: 12px;
}

.pager {
  display: flex;
  justify-content: center;
  padding: 10px 0 4px;
}

@media (max-width: 768px) {
  .featured {
    flex-direction: column;
  }

  .featured-art {
    width: 100%;
    writing-mode: horizontal-tb;
    padding: 18px 0;
  }

  .search-input {
    width: 100%;
  }

  .pager :deep(.el-pagination__total) {
    display: none;
  }
}
</style>
