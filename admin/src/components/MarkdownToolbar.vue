<script setup lang="ts">
import type { MarkdownAction } from '@/utils/markdownFormat'

interface ToolbarItem {
  key: MarkdownAction
  label: string
  title: string
  style?: 'bold' | 'italic' | 'strike' | 'mono'
}

const GROUPS: ToolbarItem[][] = [
  [
    { key: 'h1', label: 'H1', title: '一级标题' },
    { key: 'h2', label: 'H2', title: '二级标题' },
    { key: 'h3', label: 'H3', title: '三级标题' },
  ],
  [
    { key: 'bold', label: 'B', title: '加粗（选中文字后点击）', style: 'bold' },
    { key: 'italic', label: 'I', title: '斜体', style: 'italic' },
    { key: 'strike', label: 'S', title: '删除线', style: 'strike' },
  ],
  [
    { key: 'code', label: '`code`', title: '行内代码', style: 'mono' },
    { key: 'code-block', label: '{ }', title: '代码块', style: 'mono' },
  ],
  [
    { key: 'ul', label: '• 列表', title: '无序列表' },
    { key: 'ol', label: '1. 列表', title: '有序列表' },
    { key: 'quote', label: '❝', title: '引用' },
  ],
  [
    { key: 'link', label: '链接', title: '插入链接' },
    { key: 'image', label: '图片', title: '上传并插入图片' },
  ],
  [
    { key: 'table', label: '表格', title: '插入表格' },
    { key: 'hr', label: '分割线', title: '插入分割线' },
  ],
]

defineProps<{ flat?: boolean }>()
defineEmits<{ (e: 'action', action: MarkdownAction): void }>()
</script>

<template>
  <div class="md-toolbar" :class="{ flat }" role="toolbar" aria-label="Markdown 格式工具">
    <div v-for="(group, gi) in GROUPS" :key="gi" class="tb-group">
      <button
        v-for="item in group"
        :key="item.key"
        type="button"
        class="tb-btn"
        :class="item.style"
        :title="item.title"
        @click="$emit('action', item.key)"
      >
        {{ item.label }}
      </button>
    </div>
  </div>
</template>

<style scoped>
.md-toolbar {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 2px 4px;
  padding: 6px 8px;
  background: #f8fafc;
  border: 1px solid #e5e7eb;
  border-bottom: none;
  border-radius: 10px 10px 0 0;
}

.tb-group {
  display: flex;
  align-items: center;
  gap: 2px;
}

.tb-group + .tb-group {
  padding-left: 6px;
  margin-left: 2px;
  border-left: 1px solid #e5e7eb;
}

/* 嵌在已有边框容器内时去掉外层描边 */
.md-toolbar.flat {
  border: none;
  border-bottom: 1px solid #e5e7eb;
  border-radius: 0;
  background: #f8fafc;
  padding: 5px 8px;
}

.tb-btn {
  min-width: 26px;
  height: 26px;
  padding: 0 7px;
  border: 1px solid transparent;
  border-radius: 6px;
  background: transparent;
  color: #475569;
  font-size: 12px;
  line-height: 1;
  cursor: pointer;
  transition: background 0.15s, color 0.15s, border-color 0.15s;
}

.tb-btn:hover {
  background: #eef2ff;
  border-color: #c7d2fe;
  color: #4338ca;
}

.tb-btn:active {
  background: #e0e7ff;
}

.tb-btn.bold { font-weight: 800; font-family: Georgia, serif; }
.tb-btn.italic { font-style: italic; font-family: Georgia, serif; }
.tb-btn.strike { text-decoration: line-through; }
.tb-btn.mono { font-family: Consolas, 'JetBrains Mono', monospace; }
</style>
