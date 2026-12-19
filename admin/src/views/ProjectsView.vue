<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Search } from '@element-plus/icons-vue'
import { api } from '@/api/client'
import type { Project } from '@/types'

const router = useRouter()
const loading = ref(false)
const list = ref<Project[]>([])
const keyword = ref('')

const filtered = computed(() =>
  list.value.filter((p) => !keyword.value || (p.name + p.company).toLowerCase().includes(keyword.value.toLowerCase())),
)

async function load() {
  loading.value = true
  try {
    list.value = await api.get<Project[]>('/api/admin/projects')
  } catch (e: any) {
    ElMessage.error(e.message)
  } finally {
    loading.value = false
  }
}

onMounted(load)

async function remove(p: Project) {
  await ElMessageBox.confirm(`确定删除项目「${p.name}」吗？`, '删除确认', { type: 'warning' })
  try {
    await api.del(`/api/admin/projects/${p.id}`)
    ElMessage.success('已删除')
    await load()
  } catch (e: any) {
    ElMessage.error(e.message)
  }
}
</script>

<template>
  <div>
    <div class="toolbar">
      <el-input v-model="keyword" :prefix-icon="Search" placeholder="搜索项目 / 公司" clearable style="width: 240px" />
      <div class="grow" />
      <el-button type="primary" :icon="Plus" @click="router.push('/projects/editor')">新增项目</el-button>
    </div>

    <div class="page-card">
      <el-table :data="filtered" v-loading="loading">
        <el-table-column type="index" width="55" />
        <el-table-column label="封面" width="120">
          <template #default="{ row }">
            <div class="cover-cell">
              <img v-if="row.cover" :src="row.cover" alt="封面" />
              <span v-else class="cover-none">无封面</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="name" label="项目名称" min-width="200" show-overflow-tooltip />
        <el-table-column prop="category" label="分类" width="110" />
        <el-table-column prop="period" label="周期" width="150" />
        <el-table-column prop="role" label="担任角色" min-width="130" show-overflow-tooltip />
        <el-table-column label="精选" width="80">
          <template #default="{ row }">
            <el-tag v-if="row.featured" type="warning" size="small">⭐ 首页</el-tag>
            <span v-else class="none">—</span>
          </template>
        </el-table-column>
        <el-table-column label="正文" width="90">
          <template #default="{ row }">
            <el-tag v-if="row.content" type="success" effect="plain" size="small">Markdown</el-tag>
            <el-tag v-else type="info" effect="plain" size="small">待迁移</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="170" fixed="right">
          <template #default="{ row }">
            <el-button size="small" type="primary" plain @click="router.push(`/projects/${row.id}/edit`)">编辑</el-button>
            <el-button size="small" text type="danger" @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <p class="foot-tip">💡 项目正文为 Markdown 文档编辑（与博客一致），点击「编辑」进入整页编辑器。</p>
    </div>
  </div>
</template>

<style scoped>
.toolbar {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 14px;
}

.grow {
  flex: 1;
}

.cover-cell {
  width: 88px;
  height: 50px;
  border-radius: 8px;
  overflow: hidden;
  background: #f1f5f9;
  display: flex;
  align-items: center;
  justify-content: center;
}

.cover-cell img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.cover-none {
  color: #cbd5e1;
  font-size: 11px;
}

.none {
  color: #d1d5db;
}

.foot-tip {
  color: #9ca3af;
  font-size: 12.5px;
  margin: 12px 0 0;
}
</style>
