<script setup lang="ts">
import { computed, nextTick, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { ArrowLeft, Picture } from '@element-plus/icons-vue'
import { api } from '@/api/client'
import { renderMarkdown } from '@/utils/markdown'
import { applyMarkdownAction, type MarkdownAction } from '@/utils/markdownFormat'
import MarkdownToolbar from '@/components/MarkdownToolbar.vue'
import type { Project } from '@/types'

const route = useRoute()
const router = useRouter()

const editingId = computed(() => (route.name === 'project-edit' ? (route.params.id as string) : null))
const isEdit = computed(() => !!editingId.value)

const form = ref<Project>({
  id: '',
  name: '',
  category: '微服务后端',
  period: '',
  role: '',
  company: '',
  summary: '',
  description: '',
  content: '',
  cover: '',
  highlights: [],
  responsibilities: [],
  techStack: [],
  featured: false,
  sortOrder: 99,
})

const saving = ref(false)
const loading = ref(false)
const taRef = ref<HTMLTextAreaElement>()
const fileRef = ref<HTMLInputElement>()
const coverRef = ref<HTMLInputElement>()

const categoryOptions = ['AI 智能体', '微服务后端', '系统开发']

const previewHtml = computed(() =>
  form.value.content ? renderMarkdown(form.value.content) : '<p style="color:#9ca3af">左侧输入 Markdown，右侧实时预览…</p>',
)

const stats = computed(() => ({
  chars: (form.value.content ?? '').length,
  lines: (form.value.content ?? '').split('\n').length,
  readMin: Math.max(1, Math.round((form.value.content ?? '').length / 800)),
}))

async function load() {
  if (!isEdit.value) return
  loading.value = true
  try {
    const list = await api.get<Project[]>('/api/admin/projects')
    const found = list.find((p) => p.id === editingId.value)
    if (!found) {
      ElMessage.error('项目不存在')
      return
    }
    form.value = {
      ...found,
      techStack: found.techStack ?? [],
      highlights: found.highlights ?? [],
      responsibilities: found.responsibilities ?? [],
      content: found.content ?? '',
      cover: found.cover ?? '',
    }
  } catch (e: any) {
    ElMessage.error(e.message)
  } finally {
    loading.value = false
  }
}

onMounted(load)

function insertAtCursor(text: string) {
  const ta = taRef.value
  const content = form.value.content ?? ''
  const start = ta?.selectionStart ?? content.length
  const end = ta?.selectionEnd ?? start
  form.value.content = content.slice(0, start) + text + content.slice(end)
  nextTick(() => {
    ta?.focus()
    if (ta) {
      ta.selectionStart = ta.selectionEnd = start + text.length
    }
  })
}

/** 工具栏：在当前选区应用 Markdown 语法 */
function onToolbarAction(action: MarkdownAction) {
  if (action === 'image') {
    pickFile()
    return
  }
  const ta = taRef.value
  if (!ta) return
  const content = form.value.content ?? ''
  const res = applyMarkdownAction(content, ta.selectionStart ?? content.length, ta.selectionEnd ?? content.length, action)
  form.value.content = res.value
  nextTick(() => {
    ta.focus()
    ta.setSelectionRange(res.start, res.end)
  })
}

async function uploadAndInsert(file: File) {
  const fd = new FormData()
  fd.append('file', file)
  try {
    const res = await api.postForm<{ url: string; filename: string }>('/api/admin/upload', fd)
    insertAtCursor(`![${res.filename}](${res.url})`)
    ElMessage.success('图片上传成功并已插入')
  } catch (e: any) {
    ElMessage.error(e.message ?? '上传失败')
  }
}

function pickFile() {
  fileRef.value?.click()
}

function onFileChosen(ev: Event) {
  const input = ev.target as HTMLInputElement
  const file = input.files?.[0]
  if (file) void uploadAndInsert(file)
  input.value = ''
}

/** 编辑器粘贴图片直接上传 */
function onPaste(ev: ClipboardEvent) {
  const file = Array.from(ev.clipboardData?.items ?? [])
    .find((i) => i.type.startsWith('image/'))
    ?.getAsFile()
  if (file) {
    ev.preventDefault()
    void uploadAndInsert(file)
  }
}

/** 封面图上传 */
function pickCover() {
  coverRef.value?.click()
}

async function onCoverChosen(ev: Event) {
  const input = ev.target as HTMLInputElement
  const file = input.files?.[0]
  input.value = ''
  if (!file) return
  if (!/\.(png|jpe?g|webp|gif)$/i.test(file.name)) {
    ElMessage.warning('封面仅支持 PNG / JPG / WEBP / GIF')
    return
  }
  if (file.size > 2 * 1024 * 1024) {
    ElMessage.warning('封面图不能超过 2MB')
    return
  }
  const fd = new FormData()
  fd.append('file', file)
  try {
    const res = await api.postForm<{ url: string }>('/api/admin/upload', fd)
    form.value.cover = res.url
    ElMessage.success('封面上传成功，保存后生效')
  } catch (e: any) {
    ElMessage.error(e.message ?? '上传失败')
  }
}

async function save() {
  if (!form.value.name?.trim()) {
    ElMessage.warning('项目名称不能为空')
    return
  }
  saving.value = true
  const payload = {
    ...form.value,
    id: isEdit.value ? form.value.id : form.value.id?.trim() || crypto.randomUUID().replace(/-/g, '').slice(0, 24),
  }
  try {
    if (isEdit.value) {
      await api.put(`/api/admin/projects/${editingId.value}`, payload)
      ElMessage.success('项目已更新')
    } else {
      await api.post('/api/admin/projects', payload)
      ElMessage.success('项目已创建')
      router.replace(`/projects/${payload.id}/edit`)
    }
  } catch (e: any) {
    ElMessage.error(e.message)
  } finally {
    saving.value = false
  }
}
</script>

<template>
  <div class="editor-page" v-loading="loading">
    <div class="editor-top">
      <el-button :icon="ArrowLeft" text @click="router.push('/projects')">返回列表</el-button>
      <el-tag :type="isEdit ? 'info' : 'success'">{{ isEdit ? '编辑项目' : '新建项目' }}</el-tag>
      <div class="grow" />
      <el-button type="primary" :loading="saving" @click="save">{{ isEdit ? '保存修改' : '创建项目' }}</el-button>
    </div>

    <div class="editor-card page-card">
      <!-- 元信息 -->
      <div class="meta-grid">
        <el-form-item label="项目名称" required>
          <el-input v-model="form.name" maxlength="120" placeholder="请输入项目名称" />
        </el-form-item>
        <el-form-item label="分类">
          <el-select v-model="form.category" allow-create filterable default-first-option>
            <el-option v-for="c in categoryOptions" :key="c" :label="c" :value="c" />
          </el-select>
        </el-form-item>
        <el-form-item label="项目周期">
          <el-input v-model="form.period" placeholder="2026.03 - 至今" />
        </el-form-item>
        <el-form-item label="担任角色">
          <el-input v-model="form.role" placeholder="后端研发 / 项目负责人" />
        </el-form-item>
        <el-form-item label="所属公司">
          <el-input v-model="form.company" />
        </el-form-item>
        <el-form-item label="技术栈">
          <el-select
            v-model="form.techStack"
            multiple
            filterable
            allow-create
            default-first-option
            placeholder="输入后回车添加"
          >
            <el-option v-for="t in form.techStack" :key="t" :label="t" :value="t" />
          </el-select>
        </el-form-item>
        <el-form-item label="首页精选">
          <el-switch v-model="form.featured" active-text="展示在首页（⭐）" />
        </el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="form.sortOrder" :min="0" :max="999" />
        </el-form-item>
      </div>

      <el-form-item label="项目简介">
        <el-input v-model="form.summary" type="textarea" :rows="2" maxlength="300" show-word-limit placeholder="一句话摘要，列表卡片与详情元信息下方展示" />
      </el-form-item>

      <!-- 封面图 -->
      <div class="cover-block">
        <span class="cover-label">卡片封面图</span>
        <div class="cover-upload">
          <div class="cover-thumb">
            <img v-if="form.cover" :src="form.cover" alt="封面" />
            <span v-else class="cover-empty">封面图预览 16:9</span>
          </div>
          <div class="cover-ops">
            <p>用于首页「过往项目」与项目列表卡片展示<br />建议 16:9 横图，≥ 800×450，≤ 2MB</p>
            <div class="ops">
              <el-button size="small" type="primary" :icon="Picture" @click="pickCover">{{ form.cover ? '更换封面' : '上传封面' }}</el-button>
              <el-button v-if="form.cover" size="small" text type="danger" @click="form.cover = ''">移除</el-button>
            </div>
            <p class="up-tip">未上传时前台自动回退为品牌渐变色块</p>
          </div>
        </div>
        <input ref="coverRef" type="file" accept="image/*" hidden @change="onCoverChosen" />
      </div>

      <!-- Markdown 正文 -->
      <div class="split">
        <div class="pane">
          <div class="pane-head">
            <span>Markdown 编辑</span>
            <span class="pane-tip">{{ stats.chars }} 字 · {{ stats.lines }} 行 · 约 {{ stats.readMin }} 分钟</span>
            <div class="grow" />
            <el-button size="small" :icon="Picture" @click="pickFile">图片上传</el-button>
          </div>
          <MarkdownToolbar flat @action="onToolbarAction" />
          <textarea
            ref="taRef"
            v-model="form.content"
            class="md-textarea"
            spellcheck="false"
            placeholder="支持 GFM 语法、代码高亮；可直接粘贴截图自动上传…&#10;&#10;建议结构：## 项目背景 / ## 我的职责 / ## 核心技术方案 / ## 项目成果"
            @paste="onPaste"
          />
          <input ref="fileRef" type="file" accept="image/*" hidden @change="onFileChosen" />
        </div>
        <div class="pane preview-pane">
          <div class="pane-head"><span>实时预览</span></div>
          <div class="md-preview preview-scroll" v-html="previewHtml" />
        </div>
      </div>
    </div>

    <div class="save-bar">
      <el-button type="primary" size="large" :loading="saving" @click="save">{{ isEdit ? '保存修改' : '创建项目' }}</el-button>
      <span class="migrate-tip">📦 历史项目的旧表单内容已自动拼接为 Markdown 正文，可直接编辑</span>
    </div>
  </div>
</template>

<style scoped>
.editor-top {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 14px;
}

.grow {
  flex: 1;
}

.meta-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 0 18px;
}

.meta-grid :deep(.el-form-item) {
  margin-bottom: 14px;
}

.meta-grid :deep(.el-select) {
  width: 100%;
}

/* 封面 */
.cover-block {
  margin-bottom: 18px;
}

.cover-label {
  display: block;
  font-size: 13px;
  color: #374151;
  font-weight: 600;
  margin-bottom: 10px;
}

.cover-upload {
  display: flex;
  gap: 16px;
  align-items: center;
}

.cover-thumb {
  width: 230px;
  height: 118px;
  border-radius: 10px;
  overflow: hidden;
  flex-shrink: 0;
  border: 1px solid var(--el-border-color);
  background: linear-gradient(135deg, #0ea5e9, #6366f1);
  display: flex;
  align-items: center;
  justify-content: center;
}

.cover-thumb img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.cover-empty {
  color: rgba(255, 255, 255, 0.9);
  font-size: 13px;
  font-weight: 600;
}

.cover-ops p {
  font-size: 12.5px;
  color: #6b7280;
  margin: 0 0 8px;
  line-height: 1.7;
}

.cover-ops .ops {
  display: flex;
  gap: 8px;
}

.up-tip {
  margin-top: 8px;
  color: #9ca3af;
  font-size: 12px;
}

/* 分栏编辑器 */
.split {
  display: grid;
  grid-template-columns: 1fr 1fr;
  border: 1px solid var(--el-border-color);
  border-radius: 10px;
  overflow: hidden;
}

.pane-head {
  display: flex;
  align-items: center;
  gap: 2px;
  padding: 6px 10px;
  border-bottom: 1px solid var(--el-border-color);
  background: #fafafa;
  flex-wrap: wrap;
}

.pane-tip {
  font-size: 12px;
  color: #9ca3af;
  margin-left: 8px;
}

.md-textarea {
  width: 100%;
  height: 420px;
  border: none;
  resize: vertical;
  padding: 14px;
  font-family: Consolas, Menlo, monospace;
  font-size: 13px;
  line-height: 1.8;
  color: #334155;
  outline: none;
  display: block;
}

.preview-pane {
  border-left: 1px solid var(--el-border-color);
}

.preview-scroll {
  height: 452px;
  overflow: auto;
  padding: 14px 18px;
}

.md-preview :deep(h2) {
  font-size: 18px;
  margin: 14px 0 10px;
  padding-bottom: 8px;
  border-bottom: 1px solid #f1f5f9;
}

.md-preview :deep(h3) {
  font-size: 15px;
  margin: 14px 0 8px;
}

.md-preview :deep(p) {
  line-height: 1.85;
  color: #374151;
  margin: 8px 0;
  font-size: 13.5px;
}

.md-preview :deep(ul) {
  padding-left: 20px;
  margin: 8px 0;
}

.md-preview :deep(li) {
  line-height: 1.9;
  color: #374151;
  font-size: 13.5px;
}

.md-preview :deep(code) {
  background: #f1f5f9;
  border-radius: 4px;
  padding: 1px 5px;
  font-size: 12.5px;
  color: #ef4444;
}

.md-preview :deep(pre) {
  background: #0f172a;
  color: #e2e8f0;
  border-radius: 8px;
  padding: 12px 14px;
  font-size: 12.5px;
  line-height: 1.7;
  overflow: auto;
  margin: 10px 0;
}

.md-preview :deep(pre code) {
  background: none;
  color: inherit;
  padding: 0;
}

.md-preview :deep(blockquote) {
  border-left: 3px solid #93c5fd;
  background: #f8faff;
  color: #4b5563;
  padding: 8px 14px;
  border-radius: 0 8px 8px 0;
  margin: 10px 0;
  line-height: 1.8;
  font-size: 13px;
}

.md-preview :deep(img) {
  max-width: 100%;
  border-radius: 8px;
}

.save-bar {
  display: flex;
  align-items: center;
  gap: 14px;
  margin-top: 16px;
}

.migrate-tip {
  color: #9ca3af;
  font-size: 12.5px;
}

@media (max-width: 900px) {
  .meta-grid {
    grid-template-columns: 1fr;
  }
  .split {
    grid-template-columns: 1fr;
  }
  .preview-pane {
    border-left: none;
    border-top: 1px solid var(--el-border-color);
  }
}
</style>
