<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Search } from '@element-plus/icons-vue'
import { api } from '@/api/client'
import { siteUrl } from '@/utils/siteUrl'
import type { Article } from '@/types'

const router = useRouter()
const loading = ref(false)
const list = ref<Article[]>([])
const keyword = ref('')
const categoryFilter = ref('')

const categories = computed(() => [...new Set(list.value.map((a) => a.category).filter(Boolean))] as string[])

const filtered = computed(() =>
  list.value.filter(
    (a) =>
      (!keyword.value || a.title.toLowerCase().includes(keyword.value.toLowerCase())) &&
      (!categoryFilter.value || a.category === categoryFilter.value),
  ),
)

const summaryStats = computed(() => ({
  published: list.value.filter((a) => a.status === 'published').length,
  draft: list.value.filter((a) => a.status !== 'published').length,
  views: list.value.reduce((s, a) => s + (a.viewCount ?? 0), 0),
}))

async function load() {
  loading.value = true
  try {
    list.value = await api.get<Article[]>('/api/admin/articles')
  } catch (e: any) {
    ElMessage.error(e.message)
  } finally {
    loading.value = false
  }
}

onMounted(load)

async function remove(a: Article) {
  await ElMessageBox.confirm(`确定删除文章《${a.title}》吗？`, '删除确认', { type: 'warning' })
  try {
    await api.del(`/api/admin/articles/${a.id}`)
    ElMessage.success('已删除')
    await load()
  } catch (e: any) {
    ElMessage.error(e.message)
  }
}

async function togglePin(a: Article) {
  const pinned = !a.pinned
  try {
    await api.put(`/api/admin/articles/${a.id}/pin`, { pinned })
    ElMessage.success(pinned ? '已置顶（其它文章已自动取消置顶）' : '已取消置顶')
    await load()
  } catch (e: any) {
    ElMessage.error(e.message)
  }
}

function preview(a: Article) {
  window.open(siteUrl(`/blog/${a.id}`), '_blank')
}
</script>

<template>
  <div>
    <div class="toolbar">
      <el-input v-model="keyword" :prefix-icon="Search" placeholder="搜索文章标题" clearable style="width: 240px" />
      <el-select v-model="categoryFilter" placeholder="全部分类" clearable style="width: 160px">
        <el-option v-for="c in categories" :key="c" :label="c" :value="c" />
      </el-select>
      <span class="quick-stats">
        已发布 <b>{{ summaryStats.published }}</b> · 草稿 <b>{{ summaryStats.draft }}</b> · 总阅读
        <b>{{ summaryStats.views }}</b>
      </span>
      <div class="grow" />
      <el-button type="primary" :icon="Plus" @click="router.push('/articles/editor')">写文章</el-button>
    </div>

    <div class="page-card">
      <el-table :data="filtered" v-loading="loading" style="width: 100%">
        <el-table-column type="index" width="50" />
        <el-table-column prop="title" label="标题" min-width="220" show-overflow-tooltip>
          <template #default="{ row }">
            <el-tag v-if="row.pinned" size="small" type="danger" effect="plain" class="pin-tag">置顶</el-tag>
            {{ row.title }}
          </template>
        </el-table-column>
        <el-table-column prop="category" label="分类" width="100" />
        <el-table-column label="标签" width="140">
          <template #default="{ row }">
            <el-tag v-for="t in row.tags ?? []" :key="t" size="small" effect="plain" class="tag-item">{{ t }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="86">
          <template #default="{ row }">
            <el-tag :type="row.status === 'published' ? 'success' : 'info'" size="small">
              {{ row.status === 'published' ? '已发布' : '草稿' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="viewCount" label="阅读量" width="80" />
        <el-table-column prop="publishDate" label="发布日期" width="110" />
        <el-table-column label="操作" width="240" fixed="right">
          <template #default="{ row }">
            <div class="op-cell">
              <el-button size="small" text type="primary" @click="router.push(`/articles/${row.id}/edit`)">编辑</el-button>
              <el-button size="small" text @click="preview(row)">预览</el-button>
              <el-button size="small" text type="warning" @click="togglePin(row)">{{ row.pinned ? '取消置顶' : '置顶' }}</el-button>
              <el-button size="small" text type="danger" @click="remove(row)">删除</el-button>
            </div>
          </template>
        </el-table-column>
      </el-table>
    </div>
  </div>
</template>

<style scoped>
.quick-stats {
  color: #6b7280;
  font-size: 13px;
}

.quick-stats b {
  color: #1f2937;
}

.tag-item {
  margin: 0 4px 4px 0;
}

.pin-tag {
  margin-right: 6px;
}

.op-cell {
  display: flex;
  align-items: center;
  gap: 2px;
}

.op-cell :deep(.el-button) {
  padding-left: 5px;
  padding-right: 5px;
  margin-left: 0;
}
</style>
