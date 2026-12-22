<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { TopRight, Delete } from '@element-plus/icons-vue'
import { api } from '@/api/client'
import { siteUrl } from '@/utils/siteUrl'

interface CareerNode {
  id: string
  done?: boolean
  children?: CareerNode[]
}

interface CareerMapItem {
  id: string
  name: string
  icon: string
  accent: string
  grandBadge?: { title?: string; icon?: string }
  root?: CareerNode
}

const list = ref<CareerMapItem[]>([])
const loading = ref(false)

function countStats(node?: CareerNode): { total: number; done: number } {
  if (!node) return { total: 0, done: 0 }
  if (!node.children || !node.children.length) return { total: 1, done: node.done ? 1 : 0 }
  return node.children.reduce(
    (acc, c) => {
      const s = countStats(c)
      return { total: acc.total + s.total, done: acc.done + s.done }
    },
    { total: 0, done: 0 },
  )
}

async function load() {
  loading.value = true
  try {
    list.value = await api.get<CareerMapItem[]>('/api/career/maps')
  } catch (err: any) {
    ElMessage.error(err?.message || '加载失败')
  } finally {
    loading.value = false
  }
}

function openMindMap() {
  window.open(siteUrl('career'), '_blank')
}

function removeMap(row: CareerMapItem) {
  ElMessageBox.confirm(`确定删除目标脑图「${row.name}」吗？`, '删除确认', { type: 'warning' })
    .then(async () => {
      await api.del(`/api/admin/career/maps/${row.id}`)
      ElMessage.success('已删除')
      void load()
    })
    .catch(() => {})
}

onMounted(() => {
  void load()
})
</script>

<template>
  <div class="career-admin">
    <div class="head-bar">
      <div>
        <h2>规划脑图</h2>
        <p class="sub">所有创建目标、编辑节点、勾选子任务与点亮徽章均在前台脑图页的「站长模式」中直接完成。</p>
      </div>
      <el-button type="primary" :icon="TopRight" @click="openMindMap">前往脑图编辑（站长模式）</el-button>
    </div>

    <el-table v-loading="loading" :data="list" border stripe class="card-table">
      <el-table-column label="目标" min-width="200">
        <template #default="{ row }">
          <span style="margin-right: 6px; font-size: 16px">{{ row.icon || '🎯' }}</span>
          <strong>{{ row.name }}</strong>
        </template>
      </el-table-column>
      <el-table-column label="终极大勋章" min-width="180">
        <template #default="{ row }">
          <span>{{ row.grandBadge?.icon || '🏆' }} {{ row.grandBadge?.title || '—' }}</span>
        </template>
      </el-table-column>
      <el-table-column label="进度" width="220">
        <template #default="{ row }">
          <template v-for="s in [countStats(row.root)]" :key="row.id">
            <el-progress :percentage="s.total ? Math.round((s.done / s.total) * 100) : 0" :color="row.accent || '#2563eb'" />
            <small class="stat-hint">{{ s.done }} / {{ s.total }} 已点亮</small>
          </template>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="160" align="center">
        <template #default="{ row }">
          <el-button link type="primary" @click="openMindMap">编辑脑图</el-button>
          <el-button link type="danger" :icon="Delete" @click="removeMap(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
  </div>
</template>

<style scoped>
.head-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  flex-wrap: wrap;
  margin-bottom: 18px;
}
.head-bar h2 {
  margin: 0 0 4px;
  font-size: 20px;
}
.sub {
  margin: 0;
  font-size: 13px;
  color: #64748b;
}
.card-table {
  background: #fff;
  border-radius: 12px;
  overflow: hidden;
}
.stat-hint {
  color: #94a3b8;
  font-size: 11.5px;
}
</style>
