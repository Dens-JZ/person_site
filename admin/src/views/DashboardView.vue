<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { api } from '@/api/client'
import { View, Document, Picture, Trophy } from '@element-plus/icons-vue'
import type { Article } from '@/types'

interface Stat {
  label: string
  value: number
  sub: string
  icon: any
  color: string
}

const stats = ref<Stat[]>([])
const recentArticles = ref<Article[]>([])

onMounted(async () => {
  const [arts, proj, hon, edu, work] = await Promise.all([
    api.get<Article[]>('/api/admin/articles'),
    api.get<any[]>('/api/admin/projects'),
    api.get<any[]>('/api/admin/honors'),
    api.get<any[]>('/api/admin/educations'),
    api.get<any[]>('/api/admin/works'),
  ])
  const totalViews = arts.reduce((s, a) => s + (a.viewCount ?? 0), 0)
  stats.value = [
    { label: '文章总数', value: arts.length, sub: `总阅读 ${totalViews}`, icon: Document, color: '#4f46e5' },
    { label: '过往项目', value: proj.length, sub: '个', icon: Picture, color: '#0891b2' },
    { label: '荣誉证书', value: hon.length, sub: '条', icon: Trophy, color: '#b45309' },
    { label: '教育/工作经历', value: edu.length + work.length, sub: '条', icon: View, color: '#16a34a' },
  ]
  recentArticles.value = arts.slice(0, 5)
})
</script>

<template>
  <div class="dashboard">
    <el-row :gutter="18">
      <el-col v-for="(s, si) in stats" :key="s.label" :xs="12" :sm="6">
        <div class="stat-card" :style="{ borderColor: s.color + '33', animationDelay: `${si * 60}ms` }">
          <div class="stat-icon" :style="{ background: s.color + '1a', color: s.color }">
            <el-icon :size="22"><component :is="s.icon" /></el-icon>
          </div>
          <div>
            <div class="stat-value">{{ s.value }}</div>
            <div class="stat-label">{{ s.label }}</div>
            <div class="stat-sub">{{ s.sub }}</div>
          </div>
        </div>
      </el-col>
    </el-row>

    <div class="page-card recent">
      <h3>最近文章</h3>
      <el-table :data="recentArticles" style="width: 100%">
        <el-table-column prop="title" label="标题" min-width="220" show-overflow-tooltip>
          <template #default="{ row }">
            <router-link :to="`/articles/${row.id}/edit`" class="article-link">{{ row.title }}</router-link>
          </template>
        </el-table-column>
        <el-table-column prop="category" label="分类" width="110" />
        <el-table-column prop="status" label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="row.status === 'published' ? 'success' : 'info'" size="small">
              {{ row.status === 'published' ? '已发布' : '草稿' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="viewCount" label="阅读量" width="90" />
        <el-table-column prop="publishDate" label="发布日期" width="120" />
      </el-table>
    </div>
  </div>
</template>

<style scoped>
.stat-card {
  background: #fff;
  border-radius: 14px;
  padding: 18px;
  display: flex;
  gap: 14px;
  align-items: center;
  margin-bottom: 18px;
  border: 1.5px solid transparent;
  box-shadow: 0 6px 20px rgba(15, 23, 42, 0.04);
  animation: card-rise 0.4s cubic-bezier(0.22, 0.61, 0.36, 1) both;
  transition: transform 0.25s ease, box-shadow 0.25s ease;
}

.stat-card:hover {
  transform: translateY(-3px);
  box-shadow: 0 14px 32px rgba(15, 23, 42, 0.08);
}

.stat-icon {
  width: 46px;
  height: 46px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  transition: transform 0.25s ease;
}

.stat-card:hover .stat-icon {
  transform: scale(1.06);
}

.stat-value {
  font-size: 24px;
  font-weight: 700;
  line-height: 1.1;
}

.stat-label {
  color: #6b7280;
  font-size: 13px;
}

.stat-sub {
  color: #9ca3af;
  font-size: 12px;
}

.recent {
  margin-top: 4px;
}

.recent h3 {
  margin: 0 0 14px;
  font-size: 16px;
}

.article-link {
  color: var(--admin-primary);
  text-decoration: none;
}
</style>
