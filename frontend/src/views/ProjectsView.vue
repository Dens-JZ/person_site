<script setup lang="ts">
import { computed, ref } from 'vue'
import PageHead from '@/components/PageHead.vue'
import { projects } from '@/stores/portfolio'
import { Search } from '@element-plus/icons-vue'

const keyword = ref('')
const currentCat = ref('全部')

const categories = computed(() => ['全部', ...new Set(projects.value.map((p) => p.category))])

const filtered = computed(() =>
  projects.value
    .filter((p) => currentCat.value === '全部' || p.category === currentCat.value)
    .filter(
      (p) =>
        !keyword.value ||
        (p.name + p.summary + p.techStack.join(',' ) + p.company).toLowerCase().includes(keyword.value.toLowerCase()),
    ),
)

const coverStyles = [
  'linear-gradient(135deg, #0ea5e9, #6366f1)',
  'linear-gradient(135deg, #059669, #2563eb)',
  'linear-gradient(135deg, #8b5cf6, #ec4899)',
]
function coverStyle(idx: number): string {
  return coverStyles[idx % coverStyles.length]
}
</script>

<template>
  <div class="section">
    <div class="page-container">
      <PageHead title="过往项目" :subtitle="`共 ${projects.length} 个项目 · 支持按分类筛选与关键词搜索`" />

      <div class="filter-bar">
        <div class="cats">
          <span
            v-for="c in categories"
            :key="c"
            class="cat-chip"
            :class="{ active: currentCat === c }"
            @click="currentCat = c"
          >
            {{ c }}
          </span>
        </div>
        <el-input
          v-model="keyword"
          class="search-input"
          placeholder="搜索项目 / 技术 / 公司..."
          :prefix-icon="Search"
          clearable
        />
      </div>

      <el-row :gutter="22">
        <el-col v-for="(p, idx) in filtered" :key="p.id" :xs="24" :sm="12" :md="8">
          <router-link :to="`/project/${p.id}`" class="proj-card card card-hover">
            <div class="proj-cover">
              <img v-if="p.cover" :src="p.cover" :alt="p.name" loading="lazy" />
              <div v-else class="cover-fallback" :style="{ background: coverStyle(idx) }">
                <span class="cover-name">{{ p.name }}</span>
              </div>
              <div class="proj-tagline">{{ p.category }}</div>
            </div>
            <div class="proj-body">
              <div class="proj-period">{{ p.period }}</div>
              <h3>{{ p.name }}</h3>
              <el-tag size="small" type="warning" effect="plain" round class="proj-role">{{ p.role }}</el-tag>
              <p class="proj-summary">{{ p.summary }}</p>
              <div class="proj-tags">
                <el-tag v-for="t in p.techStack.slice(0, 4)" :key="t" size="small" effect="plain" round>{{ t }}</el-tag>
                <el-tag v-if="p.techStack.length > 4" size="small" type="info" effect="plain" round>+{{ p.techStack.length - 4 }}</el-tag>
              </div>
            </div>
          </router-link>
        </el-col>
      </el-row>

      <el-empty v-if="filtered.length === 0" description="没有找到匹配的项目" />
    </div>
  </div>
</template>

<style scoped>
.filter-bar {
  display: flex;
  align-items: center;
  gap: 18px;
  margin-bottom: 28px;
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

.proj-card {
  display: block;
  text-decoration: none;
  color: inherit;
  margin-bottom: 22px;
  position: relative;
  overflow: hidden;
}

.proj-cover {
  position: relative;
  height: 150px;
  overflow: hidden;
}

.proj-cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.35s;
}

.proj-card:hover .proj-cover img {
  transform: scale(1.05);
}

.cover-fallback {
  position: absolute;
  inset: 0;
  display: flex;
  align-items: center;
  justify-content: center;
}

.cover-fallback::after {
  content: '';
  position: absolute;
  inset: 0;
  background-image: radial-gradient(rgba(255, 255, 255, 0.25) 1px, transparent 1px);
  background-size: 22px 22px;
  opacity: 0.5;
}

.cover-name {
  position: relative;
  z-index: 1;
  color: #fff;
  font-size: 19px;
  font-weight: 700;
  letter-spacing: 1px;
  text-shadow: 0 2px 12px rgba(0, 0, 0, 0.3);
}

.proj-tagline {
  position: absolute;
  top: 14px;
  right: -1px;
  z-index: 2;
  background: var(--primary);
  color: #fff;
  font-size: 12px;
  padding: 4px 14px;
  border-radius: 8px 0 0 8px;
}

.proj-body {
  padding: 22px;
}

.proj-period {
  font-size: 12px;
  color: var(--text-sub);
  margin-bottom: 6px;
}

.proj-body h3 {
  margin: 0 0 10px;
  font-size: 17px;
}

.proj-role {
  margin-bottom: 10px;
}

.proj-summary {
  font-size: 13px;
  color: var(--text-sub);
  line-height: 1.75;
  margin: 10px 0 12px;
  display: -webkit-box;
  -webkit-line-clamp: 4;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.proj-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin-bottom: 10px;
}
</style>
