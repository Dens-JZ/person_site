<script setup lang="ts">
import { computed, nextTick, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { ArrowLeft, Picture } from '@element-plus/icons-vue'
import { api } from '@/api/client'
import { renderMarkdown } from '@/utils/markdown'
import { applyMarkdownAction, type MarkdownAction } from '@/utils/markdownFormat'
import MarkdownToolbar from '@/components/MarkdownToolbar.vue'
import type { Article } from '@/types'

const route = useRoute()
const router = useRouter()

const editingId = computed(() => (route.name === 'article-edit' ? (route.params.id as string) : null))
const isEdit = computed(() => !!editingId.value)

const form = ref<Article>({
  id: '',
  title: '',
  summary: '',
  content: '',
  category: '',
  tags: [],
  cover: '',
  status: 'published',
  pinned: false,
  publishDate: new Date().toISOString().slice(0, 10),
})

const saving = ref(false)
const loading = ref(false)
const taRef = ref<HTMLTextAreaElement>()
const fileRef = ref<HTMLInputElement>()

const previewHtml = computed(() => (form.value.content ? renderMarkdown(form.value.content) : '<p style="color:#9ca3af">左侧输入 Markdown，右侧实时预览…</p>'))

/** 字数/行数统计 */
const stats = computed(() => {
  const content = form.value.content ?? ''
  return {
    chars: content.length,
    lines: content.split('\n').length,
    readMin: Math.max(1, Math.round(content.length / 800)),
  }
})

async function load() {
  if (!isEdit.value) return
  loading.value = true
  try {
    const list = await api.get<Article[]>('/api/admin/articles')
    const found = list.find((a) => a.id === editingId.value)
    if (!found) {
      ElMessage.error('文章不存在')
      return
    }
    form.value = {
      ...found,
      content: found.content ?? '',
      tags: found.tags ?? [],
      pinned: Boolean(found.pinned),
    }
  } catch (e: any) {
    ElMessage.error(e.message)
  } finally {
    loading.value = false
  }
}

onMounted(load)

/** 在光标处插入文本 */
function insertAtCursor(text: string) {
  const ta = taRef.value
  if (!ta) return
  const start = ta.selectionStart ?? form.value.content.length
  const end = ta.selectionEnd ?? start
  const content = form.value.content
  form.value.content = content.slice(0, start) + text + content.slice(end)
  nextTick(() => {
    ta.focus()
    ta.selectionStart = ta.selectionEnd = start + text.length
  })
}

/** 工具栏：在当前选区应用 Markdown 语法（无选区时插入占位符并选中） */
function onToolbarAction(action: MarkdownAction) {
  if (action === 'image') {
    pickFile()
    return
  }
  const ta = taRef.value
  if (!ta) return
  const res = applyMarkdownAction(
    form.value.content ?? '',
    ta.selectionStart ?? form.value.content.length,
    ta.selectionEnd ?? form.value.content.length,
    action,
  )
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

/** 置顶立即生效，避免普通保存顺带改写更新时间 */
async function togglePin(value: string | number | boolean) {
  if (!editingId.value) return
  const pinned = Boolean(value)
  try {
    await api.put(`/api/admin/articles/${editingId.value}/pin`, { pinned })
    ElMessage.success(pinned ? '已置顶（其它文章已自动取消置顶）' : '已取消置顶')
  } catch (e: any) {
    form.value.pinned = !pinned
    ElMessage.error(e.message)
  }
}

async function save(publish = true) {
  if (!form.value.title.trim()) {
    ElMessage.warning('请填写文章标题')
    return
  }
  if (!form.value.content.trim()) {
    ElMessage.warning('正文不能为空')
    return
  }
  saving.value = true
  const status = publish ? 'published' : 'draft'
  try {
    if (isEdit.value) {
      await api.put(`/api/admin/articles/${editingId.value}`, { ...form.value, status })
      ElMessage.success('文章已更新')
    } else {
      const id = form.value.id.trim() || crypto.randomUUID().replace(/-/g, '').slice(0, 24)
      await api.post('/api/admin/articles', { ...form.value, id, status })
      ElMessage.success('文章已发布')
      router.replace(`/articles/${id}/edit`)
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
      <el-button :icon="ArrowLeft" text @click="router.push('/articles')">返回列表</el-button>
      <el-tag :type="isEdit ? 'info' : 'success'">{{ isEdit ? '编辑文章' : '新建文章' }}</el-tag>
      <div class="grow" />
      <el-button @click="save(false)" :loading="saving">存为草稿</el-button>
      <el-button type="primary" :loading="saving" @click="save(true)">
        {{ isEdit ? '保存修改' : '发布文章' }}
      </el-button>
    </div>

    <div class="editor-card page-card">
      <div class="meta-row">
        <el-input v-model="form.title" class="title-input" placeholder="文章标题..." size="large" maxlength="120" show-word-limit />
        <el-select v-model="form.category" class="cat-input" placeholder="分类" allow-create filterable default-first-option>
          <el-option v-for="c in ['分布式', '并发编程', 'AI 智能体', 'Java', '数据库', '架构设计', '踩坑记录']" :key="c" :label="c" :value="c" />
        </el-select>
      </div>

      <div class="meta-row">
        <el-select v-model="form.tags" class="tags-input" placeholder="添加标签（回车创建）" multiple filterable allow-create default-first-option>
          <el-option v-for="t in form.tags" :key="t" :label="t" :value="t" />
        </el-select>
        <el-input v-model="form.publishDate" type="date" class="date-input" />
        <el-select v-model="form.status" style="width: 120px" title="保存时生效">
          <el-option label="发布" value="published" />
          <el-option label="草稿" value="draft" />
        </el-select>
        <el-tooltip :disabled="isEdit" content="新文章发布后可在列表或编辑页置顶" placement="top">
          <el-switch
            v-model="form.pinned"
            :disabled="!isEdit"
            active-text="置顶"
            title="全站只允许一篇置顶文章"
            @change="togglePin"
          />
        </el-tooltip>
      </div>

      <el-input v-model="form.summary" type="textarea" :rows="2" placeholder="文章摘要（列表页展示）" maxlength="500" />

      <div class="split">
        <div class="pane">
          <div class="pane-head">
            <span>Markdown 编辑</span>
            <span class="pane-tip">{{ stats.chars }} 字 · {{ stats.lines }} 行 · 约 {{ stats.readMin }} 分钟</span>
            <div class="grow" />
            <el-button size="small" :icon="Picture" @click="pickFile">图片上传</el-button>
          </div>
          <MarkdownToolbar @action="onToolbarAction" />
          <textarea
            ref="taRef"
            v-model="form.content"
            class="md-textarea"
            spellcheck="false"
            placeholder="可直接选中文字后点工具栏加粗/标题/代码块；支持 GFM 语法与代码高亮，粘贴截图会自动上传…"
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
  </div>
</template>

<style scoped>
.editor-top {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 12px;
}

.editor-card {
  padding: 18px 20px 20px;
}

.meta-row {
  display: flex;
  gap: 10px;
  margin-bottom: 12px;
  flex-wrap: wrap;
}

.title-input {
  flex: 3;
  min-width: 260px;
}

.cat-input {
  width: 150px;
}

.tags-input {
  flex: 2;
  min-width: 240px;
}

.date-input {
  width: 146px;
}

.split {
  display: flex;
  gap: 14px;
  margin-top: 12px;
}

.pane {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
}

.pane-head {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 6px 2px 10px;
  font-size: 13.5px;
  color: #6b7280;
}

.pane-tip {
  color: #c4b5fd;
  font-size: 12px;
}

.md-textarea {
  flex: 1;
  min-height: 460px;
  width: 100%;
  resize: vertical;
  padding: 14px 16px;
  border: 1px solid #e5e7eb;
  border-radius: 0 0 10px 10px;
  font-family: 'JetBrains Mono', Consolas, monospace;
  font-size: 13.5px;
  line-height: 1.7;
  color: #1f2937;
  background: #fafafa;
  outline: none;
}

.md-textarea:focus {
  border-color: var(--admin-primary);
  background: #fff;
}

.preview-pane {
  background: #fff;
}

.preview-scroll {
  max-height: 560px;
  border: 1px solid #f3f4f6;
  border-radius: 10px;
  padding: 14px 16px;
  flex: 1;
}

@media (max-width: 1000px) {
  .split { flex-direction: column; }
  .md-textarea { min-height: 300px; }
}
</style>
