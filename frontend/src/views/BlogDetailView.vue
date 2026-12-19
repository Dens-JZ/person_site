<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ArrowLeft } from '@element-plus/icons-vue'
import { renderMarkdown } from '@/utils/markdown'
import { articles as fallbackArticles, type Article } from '@/data/portfolio'
import { profile } from '@/stores/portfolio'
import { api } from '@/api/client'
import { latestDate } from '@/utils/date'

const route = useRoute()
const router = useRouter()

const article = ref<Article | null>(null)
const html = computed(() => (article.value ? renderMarkdown(article.value.content) : ''))
const displayDate = computed(() =>
  latestDate(article.value?.date, article.value?.updatedAt).replace(/-/g, '/') || '—',
)

async function load() {
  const id = route.params.id as string
  article.value = null
  try {
    const res = await api.get<any>(`/api/v1/articles/${id}`)
    article.value = {
      id: res.id,
      title: res.title,
      summary: res.summary ?? '',
      content: res.content ?? '',
      category: res.category ?? '',
      tags: res.tags ?? [],
      date: res.publishDate ?? '',
      views: res.viewCount ?? 0,
      updatedAt: res.updatedAt ?? undefined,
      pinned: Boolean(res.pinned),
    }
  } catch {
    // 后端不可达时回退本地数据
    article.value = fallbackArticles.find((a) => a.id === id) ?? null
  }
}

onMounted(load)
watch(() => route.params.id, load)
</script>

<template>
  <div v-if="article" class="section">
    <div class="page-container detail-container">
      <el-button :icon="ArrowLeft" round text @click="router.back()">返回博客列表</el-button>

      <div class="article-head card">
        <el-tag effect="dark" round>{{ article.category }}</el-tag>
        <h1>{{ article.title }}</h1>
        <div class="meta">
          <el-avatar :size="30" :src="profile.avatarImage || undefined">{{ profile.logoText }}</el-avatar>
          <span>{{ profile.name }}</span>
          <el-divider direction="vertical" />
          <span>{{ displayDate }}</span>
          <el-divider direction="vertical" />
          <span>👁 {{ article.views }} 次阅读</span>
        </div>
        <div v-if="article.tags.length" class="head-tags">
          <el-tag v-for="t in article.tags" :key="t" type="primary" effect="light" round># {{ t }}</el-tag>
        </div>
      </div>

      <div class="article-body card">
        <div class="md-body" v-html="html" />
      </div>

      <div class="article-card card">
        <span>本文由 {{ profile.name }} 原创，转载请注明出处。</span>
        <el-tag type="success" effect="plain">坚持记录 · 共同成长</el-tag>
      </div>
    </div>
  </div>
  <div v-else class="section">
    <div class="page-container">
      <el-empty description="文章不存在">
        <el-button type="primary" round @click="router.push('/blog')">返回列表</el-button>
      </el-empty>
    </div>
  </div>
</template>

<style scoped>
.detail-container {
  max-width: 860px;
}

.article-head {
  padding: 30px 34px;
  margin-top: 18px;
}

.article-head h1 {
  font-size: 26px;
  margin: 14px 0;
  line-height: 1.4;
}

.meta {
  display: flex;
  align-items: center;
  gap: 10px;
  color: var(--text-sub);
  font-size: 13.5px;
  flex-wrap: wrap;
}

.head-tags {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
  margin-top: 16px;
}

.article-body {
  padding: 30px 40px;
  margin-top: 20px;
}

.article-card {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 16px 24px;
  margin-top: 20px;
  background: #f0fdf4;
  border-color: #bbf7d0;
  font-size: 13.5px;
  color: #166534;
}

@media (max-width: 768px) {
  .article-body {
    padding: 22px 20px;
  }
}
</style>
