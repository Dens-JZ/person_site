<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import { api } from '@/api/client'
import { TECH_ICONS, techIconUrl } from '@/data/techIcons'
import type { SkillIcon } from '@/types'

const loading = ref(false)
const list = ref<SkillIcon[]>([])

const dialogVisible = ref(false)
const saving = ref(false)
const isNew = ref(true)
const iconUploading = ref(false)
const sourceTab = ref<'builtin' | 'upload'>('builtin')

const form = ref<{ id: string; name: string; icon: string; sortOrder: number; enabled: boolean }>({
  id: '',
  name: '',
  icon: '',
  sortOrder: 99,
  enabled: true,
})

const suggestName = computed(() => TECH_ICONS.find((t) => t.key === form.value.icon)?.name ?? '')

async function load() {
  loading.value = true
  try {
    list.value = await api.get<SkillIcon[]>('/api/admin/skill-icons')
  } catch (e: any) {
    ElMessage.error(e.message)
  } finally {
    loading.value = false
  }
}

onMounted(load)

function openCreate() {
  isNew.value = true
  sourceTab.value = 'builtin'
  form.value = { id: '', name: '', icon: '', sortOrder: (list.value.length + 1) as number, enabled: true }
  dialogVisible.value = true
}

function openEdit(row: SkillIcon) {
  isNew.value = false
  sourceTab.value = row.icon.startsWith('/') ? 'upload' : 'builtin'
  form.value = {
    id: row.id,
    name: row.name,
    icon: row.icon,
    sortOrder: row.sortOrder ?? 99,
    enabled: row.enabled !== false,
  }
  dialogVisible.value = true
}

function pickIcon(key: string) {
  form.value.icon = key
  if (!form.value.name.trim() && isNew.value) {
    form.value.name = TECH_ICONS.find((t) => t.key === key)?.name ?? ''
  }
}

async function uploadIcon(ev: Event) {
  const input = ev.target as HTMLInputElement
  const file = input.files?.[0]
  input.value = ''
  if (!file) return
  if (!/\.(png|jpe?g|webp|gif|svg|ico)$/i.test(file.name)) {
    ElMessage.warning('仅支持 PNG / JPG / WEBP / GIF / SVG / ICO 图片')
    return
  }
  if (file.size > 2 * 1024 * 1024) {
    ElMessage.warning('图标不能超过 2MB')
    return
  }
  iconUploading.value = true
  try {
    const fd = new FormData()
    fd.append('file', file)
    const res = await api.postForm<{ url: string }>('/api/admin/upload', fd)
    form.value.icon = res.url
    ElMessage.success('图标已上传')
  } catch (e: any) {
    ElMessage.error(e.message ?? '上传失败')
  } finally {
    iconUploading.value = false
  }
}

async function save() {
  if (!form.value.name.trim()) {
    ElMessage.warning('请填写名称')
    return
  }
  if (!form.value.icon) {
    ElMessage.warning('请选择内置图标或上传自定义图标')
    return
  }
  saving.value = true
  try {
    if (isNew.value) {
      await api.post('/api/admin/skill-icons', { ...form.value, id: undefined })
      ElMessage.success('图标已添加')
    } else {
      await api.put(`/api/admin/skill-icons/${form.value.id}`, { ...form.value })
      ElMessage.success('图标已更新')
    }
    dialogVisible.value = false
    await load()
  } catch (e: any) {
    ElMessage.error(e.message)
  } finally {
    saving.value = false
  }
}

async function toggleEnabled(row: SkillIcon) {
  try {
    await api.put(`/api/admin/skill-icons/${row.id}`, { ...row, enabled: row.enabled !== false })
  } catch (e: any) {
    ElMessage.error(e.message)
  }
  await load()
}

async function remove(row: SkillIcon) {
  await ElMessageBox.confirm(`确定删除图标「${row.name}」吗？`, '删除确认', { type: 'warning' })
  try {
    await api.del(`/api/admin/skill-icons/${row.id}`)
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
      <span class="page-hint">按排序展示于首页「技术栈」滚动流（两行反向滚动，悬停暂停）</span>
      <div class="grow" />
      <el-button type="primary" :icon="Plus" @click="openCreate">新增图标</el-button>
    </div>

    <div class="page-card">
      <el-table :data="list" v-loading="loading">
        <el-table-column label="排序" width="80">
          <template #default="{ row }">
            <el-tag effect="plain" size="small" round>{{ row.sortOrder ?? 99 }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="预览" width="120">
          <template #default="{ row }">
            <div class="icon-cell">
              <img :src="techIconUrl(row.icon)" :alt="row.name" />
              <strong>{{ row.name }}</strong>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="name" label="名称" width="160" show-overflow-tooltip />
        <el-table-column label="图标来源" min-width="160">
          <template #default="{ row }">
            <el-tag v-if="row.icon.startsWith('/upload')" type="warning" effect="plain" size="small">自定义上传</el-tag>
            <el-tag v-else type="info" effect="plain" size="small">内置 · {{ row.icon }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="启用" width="90">
          <template #default="{ row }">
            <el-switch :model-value="row.enabled !== false" @change="toggleEnabled(row)" />
          </template>
        </el-table-column>
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button size="small" @click="openEdit(row)">编辑</el-button>
            <el-button size="small" text type="danger" @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <p class="foot-tip">💡 建议总数 ≤ 24 个以保证两行滚动效果最佳；停用后立即从前台滚动流隐藏。</p>
    </div>

    <el-dialog v-model="dialogVisible" :title="isNew ? '新增技能图标' : '编辑技能图标'" width="640px" top="4vh">
      <div class="seg">
        <span :class="{ on: sourceTab === 'builtin' }" @click="sourceTab = 'builtin'">从内置图标库选择</span>
        <span :class="{ on: sourceTab === 'upload' }" @click="sourceTab = 'upload'">上传自定义图标</span>
      </div>

      <el-form label-width="88px" label-position="left">
        <el-form-item label="名称" required>
          <el-input v-model="form.name" maxlength="20" style="width: 240px" placeholder="悬停提示文案，如：Spring Boot" />
        </el-form-item>

        <el-form-item v-if="sourceTab === 'builtin'" label="内置图标" required>
          <div class="icon-grid">
            <div
              v-for="t in TECH_ICONS"
              :key="t.key"
              class="pick"
              :class="{ on: form.icon === t.key }"
              @click="pickIcon(t.key)"
            >
              <img :src="techIconUrl(t.key)" :alt="t.name" loading="lazy" />
              <span>{{ t.name }}</span>
            </div>
          </div>
        </el-form-item>

        <el-form-item v-else label="自定义图标" required>
          <div class="upload-zone">
            <div v-if="form.icon.startsWith('/')" class="uploaded">
              <img :src="techIconUrl(form.icon)" alt="图标" />
              <span class="url">{{ form.icon }}</span>
              <el-button size="small" text type="danger" @click="form.icon = ''">移除</el-button>
            </div>
            <label v-else class="up-btn" :class="{ busy: iconUploading }">
              {{ iconUploading ? '上传中…' : '点击上传图标' }}
              <input type="file" accept="image/*" hidden :disabled="iconUploading" @change="uploadIcon" />
            </label>
            <p class="up-tip">建议 1:1 方形 SVG / PNG，≤ 2MB（如企业微信、内部系统等无现成 Logo 的图标）</p>
          </div>
        </el-form-item>

        <div class="form-row">
          <el-form-item label="排序">
            <el-input-number v-model="form.sortOrder" :min="0" :max="999" />
          </el-form-item>
          <el-form-item label="启用">
            <el-switch v-model="form.enabled" active-text="显示在前台滚动流" />
          </el-form-item>
        </div>
      </el-form>

      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">确 定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.toolbar {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 14px;
}

.page-hint {
  color: #9ca3af;
  font-size: 12.5px;
}

.grow {
  flex: 1;
}

.icon-cell {
  display: flex;
  align-items: center;
  gap: 10px;
}

.icon-cell img {
  width: 30px;
  height: 30px;
  object-fit: contain;
}

.foot-tip {
  color: #9ca3af;
  font-size: 12.5px;
  margin: 12px 0 0;
}

/* 弹窗 */
.seg {
  display: inline-flex;
  background: #f1f5f9;
  border-radius: 8px;
  padding: 3px;
  margin-bottom: 16px;
}

.seg span {
  padding: 6px 14px;
  border-radius: 6px;
  font-size: 12.5px;
  cursor: pointer;
  color: #64748b;
}

.seg span.on {
  background: #fff;
  color: var(--el-text-color-primary);
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.1);
  font-weight: 600;
}

.icon-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(72px, 1fr));
  gap: 8px;
  max-height: 240px;
  overflow: auto;
  border: 1px solid #f1f5f9;
  border-radius: 10px;
  padding: 12px;
  width: 100%;
}

.pick {
  border: 1px solid var(--el-border-color);
  border-radius: 10px;
  padding: 8px 4px;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 5px;
  cursor: pointer;
  transition: all 0.15s;
}

.pick img {
  width: 30px;
  height: 30px;
  object-fit: contain;
}

.pick span {
  font-size: 10.5px;
  color: #6b7280;
  text-align: center;
  line-height: 1.2;
}

.pick:hover {
  border-color: var(--el-color-primary);
}

.pick.on {
  border-color: var(--el-color-primary);
  background: #eff6ff;
  box-shadow: 0 0 0 1px var(--el-color-primary) inset;
}

.upload-zone {
  width: 100%;
  border: 1.5px dashed #c7d2fe;
  background: #f8faff;
  border-radius: 10px;
  padding: 20px;
  text-align: center;
}

.uploaded {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 10px;
}

.uploaded img {
  width: 36px;
  height: 36px;
  object-fit: contain;
}

.uploaded .url {
  color: #6b7280;
  font-size: 12px;
}

.up-btn {
  display: inline-block;
  border: 1px solid var(--el-color-primary);
  color: var(--el-color-primary);
  border-radius: 8px;
  padding: 8px 18px;
  font-size: 13px;
  cursor: pointer;
}

.up-btn:hover,
.up-btn.busy {
  background: var(--el-color-primary);
  color: #fff;
}

.up-tip {
  color: #9ca3af;
  font-size: 12px;
  margin: 10px 0 0;
}

.form-row {
  display: flex;
  gap: 14px;
  flex-wrap: wrap;
}
</style>
