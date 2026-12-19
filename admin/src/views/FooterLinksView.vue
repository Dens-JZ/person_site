<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Delete, Top, Bottom } from '@element-plus/icons-vue'
import { api } from '@/api/client'

type LinkIcon = 'github' | 'gitee' | 'none'

interface FooterLink {
  label: string
  url: string
  icon: LinkIcon
}

interface FooterLinkGroup {
  title: string
  links: FooterLink[]
}

const ICON_OPTIONS: Array<{ label: string; value: LinkIcon }> = [
  { label: '无图标', value: 'none' },
  { label: 'GitHub', value: 'github' },
  { label: 'Gitee', value: 'gitee' },
]

const loading = ref(false)
const saving = ref(false)
const groups = ref<FooterLinkGroup[]>([])

async function load() {
  loading.value = true
  try {
    const data = await api.get<FooterLinkGroup[]>('/api/admin/site/footer-links')
    groups.value = (data ?? []).map((g) => ({
      title: g.title ?? '',
      links: (g.links ?? []).map((l) => ({
        label: l.label ?? '',
        url: l.url ?? '',
        icon: (l.icon as LinkIcon) || 'none',
      })),
    }))
  } catch (e: any) {
    ElMessage.error(e.message)
  } finally {
    loading.value = false
  }
}

onMounted(load)

function addGroup() {
  if (groups.value.length >= 8) {
    ElMessage.warning('最多只能配置 8 个分组')
    return
  }
  groups.value.push({ title: '新分组', links: [{ label: '', url: '', icon: 'none' }] })
}

async function removeGroup(index: number) {
  await ElMessageBox.confirm(`确定删除分组「${groups.value[index]?.title || '未命名'}」吗？`, '删除确认', {
    type: 'warning',
  })
  groups.value.splice(index, 1)
}

function moveGroup(index: number, offset: number) {
  const target = index + offset
  if (target < 0 || target >= groups.value.length) return
  const [item] = groups.value.splice(index, 1)
  groups.value.splice(target, 0, item)
}

function addLink(group: FooterLinkGroup) {
  if (group.links.length >= 12) {
    ElMessage.warning('每个分组最多 12 个链接')
    return
  }
  group.links.push({ label: '', url: '', icon: 'none' })
}

function removeLink(group: FooterLinkGroup, index: number) {
  group.links.splice(index, 1)
}

function moveLink(group: FooterLinkGroup, index: number, offset: number) {
  const target = index + offset
  if (target < 0 || target >= group.links.length) return
  const [item] = group.links.splice(index, 1)
  group.links.splice(target, 0, item)
}

function validate(): boolean {
  for (const [gi, group] of groups.value.entries()) {
    const title = group.title.trim()
    if (!title) {
      ElMessage.warning(`第 ${gi + 1} 个分组的标题不能为空`)
      return false
    }
    if (!group.links.length) {
      ElMessage.warning(`分组「${title}」至少需要一个链接`)
      return false
    }
    for (const link of group.links) {
      const label = link.label.trim()
      const url = link.url.trim()
      if (!label) {
        ElMessage.warning(`分组「${title}」里有链接标题为空`)
        return false
      }
      if (!/^https?:\/\//i.test(url)) {
        ElMessage.warning(`链接「${label}」的地址必须以 http:// 或 https:// 开头`)
        return false
      }
    }
  }
  return true
}

async function save() {
  if (!validate()) return
  saving.value = true
  try {
    const data = await api.put<FooterLinkGroup[]>('/api/admin/site/footer-links', groups.value)
    groups.value = (data ?? []).map((g) => ({
      title: g.title ?? '',
      links: (g.links ?? []).map((l) => ({
        label: l.label ?? '',
        url: l.url ?? '',
        icon: (l.icon as LinkIcon) || 'none',
      })),
    }))
    ElMessage.success('底部链接已保存，前台页脚即时生效')
  } catch (e: any) {
    ElMessage.error(e.message)
  } finally {
    saving.value = false
  }
}
</script>

<template>
  <div class="footer-links-page" v-loading="loading">
    <div class="page-card intro-card">
      <div>
        <h3>底部链接配置</h3>
        <p>配置前台页脚的分组标题与链接地址；整组保存后即时生效。没有配置时前台使用默认链接。</p>
      </div>
      <el-button type="primary" :loading="saving" @click="save">保存全部</el-button>
    </div>

    <el-empty v-if="!groups.length && !loading" description="还没有配置分组，点击下方按钮添加">
      <el-button type="primary" :icon="Plus" @click="addGroup">新增分组</el-button>
    </el-empty>

    <div v-for="(group, gi) in groups" :key="gi" class="page-card group-card">
      <div class="group-head">
        <span class="group-index">{{ gi + 1 }}</span>
        <el-input v-model="group.title" class="group-title" maxlength="30" show-word-limit placeholder="分组标题，如：友情链接" />
        <div class="group-actions">
          <el-button text :icon="Top" :disabled="gi === 0" @click="moveGroup(gi, -1)">上移</el-button>
          <el-button text :icon="Bottom" :disabled="gi === groups.length - 1" @click="moveGroup(gi, 1)">下移</el-button>
          <el-button text type="danger" :icon="Delete" @click="removeGroup(gi)">删除分组</el-button>
        </div>
      </div>

      <div class="link-list">
        <div v-for="(link, li) in group.links" :key="li" class="link-row">
          <el-input v-model="link.label" placeholder="链接标题" maxlength="40" class="link-label" />
          <el-input v-model="link.url" placeholder="https://..." maxlength="500" class="link-url" />
          <el-select v-model="link.icon" class="link-icon">
            <el-option v-for="opt in ICON_OPTIONS" :key="opt.value" :label="opt.label" :value="opt.value" />
          </el-select>
          <div class="row-actions">
            <el-button text :icon="Top" :disabled="li === 0" @click="moveLink(group, li, -1)" />
            <el-button text :icon="Bottom" :disabled="li === group.links.length - 1" @click="moveLink(group, li, 1)" />
            <el-button text type="danger" :icon="Delete" @click="removeLink(group, li)" />
          </div>
        </div>
      </div>

      <el-button text type="primary" :icon="Plus" @click="addLink(group)">添加链接</el-button>
    </div>

    <div class="footer-actions">
      <el-button :icon="Plus" @click="addGroup">新增分组</el-button>
      <el-button type="primary" :loading="saving" @click="save">保存全部</el-button>
    </div>

    <div v-if="groups.length" class="page-card preview-card">
      <h4>前台预览</h4>
      <div class="preview-line">
        <template v-for="(group, gi) in groups" :key="gi">
          <span v-if="gi > 0" class="sep">·</span>
          <b>{{ group.title || '未命名分组' }}</b>
          <span v-for="link in group.links" :key="link.label" class="preview-link">
            {{ link.label || '未命名链接' }} <i>↗</i>
          </span>
        </template>
      </div>
    </div>
  </div>
</template>

<style scoped>
.footer-links-page {
  max-width: 1080px;
}

.intro-card {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 16px;
  flex-wrap: wrap;
}

.intro-card h3 {
  margin: 0;
  font-size: 16px;
  color: #1f2937;
}

.intro-card p {
  margin: 6px 0 0;
  font-size: 12.5px;
  line-height: 1.7;
  color: #94a3b8;
}

.group-card {
  margin-bottom: 16px;
}

.group-head {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
  padding-bottom: 13px;
  border-bottom: 1px solid #f1f4fa;
}

.group-index {
  width: 24px;
  height: 24px;
  border-radius: 7px;
  background: #eef2ff;
  color: #4338ca;
  font-size: 12px;
  font-weight: 600;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.group-title {
  width: 280px;
}

.group-actions {
  margin-left: auto;
  display: flex;
  align-items: center;
  gap: 2px;
}

.link-list {
  margin-top: 12px;
}

.link-row {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 10px;
  flex-wrap: wrap;
}

.link-label {
  width: 180px;
}

.link-url {
  flex: 1;
  min-width: 260px;
}

.link-icon {
  width: 115px;
}

.row-actions {
  display: flex;
  align-items: center;
  gap: 0;
}

.footer-actions {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  margin-top: 4px;
}

.preview-card {
  margin-top: 16px;
}

.preview-card h4 {
  margin: 0 0 10px;
  font-size: 13px;
  color: #64748b;
}

.preview-line {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px 10px;
  padding: 12px 14px;
  border-radius: 10px;
  background: #f8faff;
  color: #475569;
  font-size: 12.5px;
}

.preview-line b {
  color: #64748b;
  font-weight: 600;
}

.preview-link {
  color: #2563eb;
}

.preview-link i {
  font-style: normal;
  font-size: 10px;
  opacity: 0.7;
}

.sep {
  color: #cbd5e1;
}

@media (max-width: 760px) {
  .group-title {
    width: 100%;
  }

  .group-actions {
    margin-left: 0;
    width: 100%;
    justify-content: flex-end;
  }

  .link-label,
  .link-url,
  .link-icon {
    width: 100%;
  }

  .row-actions {
    margin-left: auto;
  }
}
</style>
