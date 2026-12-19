<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Plus, Delete } from '@element-plus/icons-vue'
import { api } from '@/api/client'
import type { SkillGroup } from '@/types'

const loading = ref(false)
const saving = ref(false)
const groups = ref<SkillGroup[]>([])

async function load() {
  loading.value = true
  try {
    const site = await api.get<any>('/api/v1/site')
    groups.value = site.skillGroups ?? []
  } catch (e: any) {
    ElMessage.error(e.message)
  } finally {
    loading.value = false
  }
}

onMounted(load)

function addGroup() {
  groups.value.push({ name: '新分组', items: [] })
}

function removeGroup(index: number) {
  groups.value.splice(index, 1)
}

async function save() {
  // 过滤空分组
  const payload = groups.value
    .map((g) => ({ name: g.name.trim(), items: g.items.map((i) => i.trim()).filter(Boolean) }))
    .filter((g) => g.name && g.items.length)
  if (!payload.length) {
    ElMessage.warning('至少保留一个非空分组')
    return
  }
  saving.value = true
  try {
    await api.put('/api/admin/skills', payload)
    ElMessage.success('技能已保存，前台实时生效')
    await load()
  } catch (e: any) {
    ElMessage.error(e.message)
  } finally {
    saving.value = false
  }
}
</script>

<template>
  <div v-loading="loading" class="skills-page">
    <div class="toolbar">
      <span class="hint">技能墙将按分组展示在首页「技术栈」区域</span>
      <div class="grow" />
      <el-button :icon="Plus" @click="addGroup">添加分组</el-button>
      <el-button type="primary" :loading="saving" @click="save">保存全部</el-button>
    </div>

    <el-row :gutter="16">
      <el-col v-for="(g, gi) in groups" :key="gi" :xs="24" :sm="12" :md="8" class="group-col">
        <div class="page-card group-card">
          <div class="group-head">
            <el-input v-model="g.name" placeholder="分组名称" size="small" class="group-name" />
            <el-button :icon="Delete" size="small" text type="danger" @click="removeGroup(gi)">删除</el-button>
          </div>
          <el-select v-model="g.items" multiple filterable allow-create default-first-option placeholder="输入技能后回车" class="items-select">
            <el-option v-for="i in g.items" :key="i" :label="i" :value="i" />
          </el-select>
        </div>
      </el-col>
    </el-row>
  </div>
</template>

<style scoped>
.hint {
  color: #9ca3af;
  font-size: 13px;
}

.group-col {
  margin-bottom: 16px;
}

.group-card {
  height: 100%;
}

.group-head {
  display: flex;
  gap: 8px;
  margin-bottom: 10px;
}

.group-name {
  flex: 1;
  font-weight: 600;
}

.items-select {
  width: 100%;
}
</style>
