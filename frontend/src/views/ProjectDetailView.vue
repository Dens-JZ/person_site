<script setup lang="ts">
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { projects } from '@/stores/portfolio'
import { renderMarkdown } from '@/utils/markdown'
import { ArrowLeft } from '@element-plus/icons-vue'

const route = useRoute()
const router = useRouter()

const project = computed(() => projects.value.find((p) => p.id === route.params.id))

/** Markdown 正文：优先 content，兼容仅有旧表单字段的历史数据 */
const html = computed(() => {
  const p = project.value
  if (!p) return ''
  const md = p.content?.trim()
    ? p.content
    : [
        p.description ? `## 项目简介\n\n${p.description}` : '',
        p.responsibilities?.length ? `## 主要工作\n\n${p.responsibilities.map((r) => `- ${r}`).join('\n')}` : '',
        p.highlights?.length ? `## 项目亮点\n\n${p.highlights.map((h) => `- ${h}`).join('\n')}` : '',
      ]
        .filter(Boolean)
        .join('\n\n')
  return md ? renderMarkdown(md) : ''
})

const related = computed(() =>
  projects.value.filter((p) => p.id !== route.params.id && p.category === project.value?.category).slice(0, 2),
)
</script>

<template>
  <div v-if="project" class="section">
    <div class="page-container detail-container">
      <el-button :icon="ArrowLeft" round text @click="router.back()">返回项目列表</el-button>

      <!-- 封面横幅 -->
      <div class="detail-cover">
        <img v-if="project.cover" :src="project.cover" :alt="project.name" />
        <div v-else class="cover-fallback">
          <span class="cover-name">{{ project.name }}</span>
        </div>
        <span class="cover-cat">{{ project.category }}</span>
      </div>

      <!-- 标题 + 元信息 -->
      <div class="detail-head">
        <h1>{{ project.name }}</h1>
        <div class="detail-meta">
          <span v-if="project.period">📅 {{ project.period }}</span>
          <span v-if="project.role">👤 {{ project.role }}</span>
          <span v-if="project.company">🏢 {{ project.company }}</span>
        </div>
        <div class="detail-stack">
          <el-tag v-for="t in project.techStack" :key="t" effect="plain" round>{{ t }}</el-tag>
        </div>
      </div>

      <!-- Markdown 正文 -->
      <div class="detail-body card">
        <div class="md-body" v-html="html" />
        <div class="detail-end">· 完 ·</div>
      </div>

      <!-- 同类项目 -->
      <template v-if="related.length">
        <h2 class="rel-title">同类项目</h2>
        <el-row :gutter="20">
          <el-col v-for="p in related" :key="p.id" :xs="24" :md="12">
            <router-link :to="`/project/${p.id}`" class="rel-card card card-hover">
              <strong>{{ p.name }}</strong>
              <span>{{ p.period }}</span>
            </router-link>
          </el-col>
        </el-row>
      </template>
    </div>
  </div>
  <div v-else class="section">
    <div class="page-container"><el-empty description="项目不存在"><el-button type="primary" round @click="router.push('/project')">返回列表</el-button></el-empty></div>
  </div>
</template>

<style scoped>
.detail-container {
  max-width: 900px;
}

/* ===== 封面横幅 ===== */
.detail-cover {
  position: relative;
  height: 300px;
  border-radius: 18px;
  overflow: hidden;
  margin-top: 18px;
  margin-bottom: -46px;
  box-shadow: 0 18px 44px rgba(15, 23, 42, 0.18);
  z-index: 2;
}

.detail-cover img {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.cover-fallback {
  position: absolute;
  inset: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #0ea5e9 0%, #6366f1 60%, #7c3aed 100%);
}

.cover-fallback::after {
  content: '';
  position: absolute;
  inset: 0;
  background-image: radial-gradient(rgba(255, 255, 255, 0.22) 1px, transparent 1px);
  background-size: 24px 24px;
  opacity: 0.55;
}

.cover-name {
  position: relative;
  z-index: 1;
  color: #fff;
  font-size: 32px;
  font-weight: 800;
  letter-spacing: 2px;
  text-shadow: 0 2px 18px rgba(0, 0, 0, 0.35);
}

.cover-cat {
  position: absolute;
  top: 14px;
  left: 14px;
  z-index: 2;
  background: rgba(0, 0, 0, 0.32);
  backdrop-filter: blur(4px);
  color: #fff;
  font-size: 12px;
  padding: 4px 12px;
  border-radius: 20px;
  border: 1px solid rgba(255, 255, 255, 0.25);
}

/* ===== 标题 + 元信息 ===== */
.detail-head {
  position: relative;
  z-index: 3;
  background: #fff;
  border: 1px solid var(--border);
  border-bottom: none;
  border-radius: 16px 16px 0 0;
  padding: 60px 36px 0;
  box-shadow: 0 -10px 30px rgba(15, 23, 42, 0.06);
}

.detail-head h1 {
  margin: 0 0 10px;
  font-size: 27px;
}

.detail-meta {
  display: flex;
  align-items: center;
  gap: 14px;
  flex-wrap: wrap;
  color: var(--text-sub);
  font-size: 13px;
  padding-bottom: 14px;
  border-bottom: 1px solid #f1f5f9;
}

.detail-stack {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  padding: 14px 0 6px;
}

/* ===== 正文 ===== */
.detail-body {
  border-top: none;
  border-radius: 0 0 16px 16px;
  padding: 10px 36px 26px;
}

.detail-end {
  text-align: center;
  color: #cbd5e1;
  letter-spacing: 6px;
  margin-top: 28px;
}

.rel-title {
  font-size: 20px;
  margin: 30px 0 14px;
}

.rel-card {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 18px 22px;
  text-decoration: none;
  color: inherit;
  margin-bottom: 14px;
}

.rel-card span {
  color: var(--text-sub);
  font-size: 13px;
}

@media (max-width: 768px) {
  .detail-cover {
    height: 190px;
  }
  .cover-name {
    font-size: 22px;
  }
  .detail-head,
  .detail-body {
    padding-left: 20px;
    padding-right: 20px;
  }
}
</style>
