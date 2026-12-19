<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import { api } from '@/api/client'
import type { Honor } from '@/types'

type HonorLevel = '荣誉' | '证书'
type DisplayType = 'timeline' | 'grid' | 'ring'

const LEVELS: Array<{ key: HonorLevel; label: string; icon: string; hint: string }> = [
  { key: '荣誉', label: '荣誉', icon: '🏆', hint: '优秀毕业生、优秀班干部、奖学金、竞赛获奖等' },
  { key: '证书', label: '证书', icon: '📜', hint: '驾驶证、英语等级、普通话、职业资格 / 工程师证书等' },
]

const DISPLAY_TYPES: Array<{ value: DisplayType; label: string; desc: string }> = [
  { value: 'timeline', label: '时间轴', desc: '左右交错时间线,适合按时间浏览' },
  { value: 'grid', label: '荣誉墙', desc: '三列证书卡片墙,信息密度高' },
  { value: 'ring', label: '环形', desc: '证书围成旋转轨道,视觉焦点强' },
]

const loading = ref(false)
const list = ref<Honor[]>([])
const activeTab = ref<HonorLevel>('荣誉')
const dialogVisible = ref(false)
const saving = ref(false)
const isNew = ref(true)

/* ===== 前台展示设置 ===== */
const savingSettings = ref(false)
const settings = ref<{ displayType: DisplayType; ringPeriod: number }>({
  displayType: 'timeline',
  ringPeriod: 60,
})

const emptyForm = (level: HonorLevel): Honor => ({
  id: '',
  title: '',
  level,
  dateLabel: '',
  description: '',
  sortOrder: 99,
})
const form = ref<Honor>(emptyForm('荣誉'))

const levelOf = (h: Honor): HonorLevel => (h.level === '证书' ? '证书' : '荣誉')

const rows = computed(() =>
  list.value
    .filter((h) => levelOf(h) === activeTab.value)
    .slice()
    .sort((a, b) => (a.sortOrder ?? 99) - (b.sortOrder ?? 99)),
)

const counts = computed(() => ({
  荣誉: list.value.filter((h) => levelOf(h) === '荣誉').length,
  证书: list.value.filter((h) => levelOf(h) === '证书').length,
}))

const current = computed(() => LEVELS.find((l) => l.key === activeTab.value) ?? LEVELS[0])
const currentDisplay = computed(() => DISPLAY_TYPES.find((t) => t.value === settings.value.displayType) ?? DISPLAY_TYPES[0])

async function load() {
  loading.value = true
  try {
    list.value = await api.get<Honor[]>('/api/admin/honors')
  } catch (e: any) {
    ElMessage.error(e.message)
  } finally {
    loading.value = false
  }
}

async function loadSettings() {
  try {
    const data = await api.get<{ displayType: DisplayType; ringPeriod: number }>('/api/admin/honors/settings')
    settings.value = {
      displayType: data?.displayType ?? 'timeline',
      ringPeriod: data?.ringPeriod ?? 60,
    }
  } catch (e: any) {
    ElMessage.error('展示设置加载失败：' + e.message)
  }
}

async function saveSettings() {
  savingSettings.value = true
  try {
    const data = await api.put<{ displayType: DisplayType; ringPeriod: number }>('/api/admin/honors/settings', {
      displayType: settings.value.displayType,
      ringPeriod: settings.value.ringPeriod,
    })
    settings.value = {
      displayType: data?.displayType ?? settings.value.displayType,
      ringPeriod: data?.ringPeriod ?? settings.value.ringPeriod,
    }
    ElMessage.success('展示设置已保存，前台荣誉页即时生效')
  } catch (e: any) {
    ElMessage.error(e.message)
  } finally {
    savingSettings.value = false
  }
}

onMounted(() => {
  void load()
  void loadSettings()
})

function openCreate() {
  form.value = emptyForm(activeTab.value)
  isNew.value = true
  dialogVisible.value = true
}

function openEdit(h: Honor) {
  form.value = { ...h, level: levelOf(h) }
  isNew.value = false
  dialogVisible.value = true
}

async function save() {
  if (!form.value.title.trim()) {
    ElMessage.warning(form.value.level === '证书' ? '证书名称不能为空' : '荣誉名称不能为空')
    return
  }
  saving.value = true
  try {
    const payload = { ...form.value, id: form.value.id.trim() || `honor-${Date.now()}` }
    if (isNew.value) await api.post('/api/admin/honors', payload)
    else await api.put(`/api/admin/honors/${form.value.id}`, payload)
    ElMessage.success(isNew.value ? '已创建' : '已更新')
    activeTab.value = form.value.level as HonorLevel
    dialogVisible.value = false
    await load()
  } catch (e: any) {
    ElMessage.error(e.message)
  } finally {
    saving.value = false
  }
}

async function remove(h: Honor) {
  const label = levelOf(h)
  await ElMessageBox.confirm(`确定删除${label}「${h.title}」吗？`, '删除确认', { type: 'warning' })
  try {
    await api.del(`/api/admin/honors/${h.id}`)
    ElMessage.success('已删除')
    await load()
  } catch (e: any) {
    ElMessage.error(e.message)
  }
}
</script>

<template>
  <div>
    <!-- 前台展示设置 -->
    <div class="page-card display-card">
      <div class="dc-head">
        <div>
          <h3>前台展示设置</h3>
          <p>控制前台「荣誉」页面的展示方式，保存后立即生效。当前：{{ currentDisplay.label }}<template v-if="settings.displayType === 'ring'"> · {{ settings.ringPeriod }}s / 圈</template></p>
        </div>
        <el-button type="primary" :loading="savingSettings" @click="saveSettings">保存设置</el-button>
      </div>

      <div class="type-cards">
        <button
          v-for="t in DISPLAY_TYPES"
          :key="t.value"
          type="button"
          class="type-card"
          :class="{ on: settings.displayType === t.value }"
          @click="settings.displayType = t.value"
        >
          <span class="type-icon">
            <svg v-if="t.value === 'timeline'" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7">
              <path d="M12 3v18" />
              <circle cx="12" cy="7" r="1.6" fill="currentColor" stroke="none" />
              <circle cx="12" cy="17" r="1.6" fill="currentColor" stroke="none" />
              <rect x="3" y="5" width="6" height="4" rx="1" />
              <rect x="15" y="15" width="6" height="4" rx="1" />
            </svg>
            <svg v-else-if="t.value === 'grid'" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7">
              <rect x="3" y="3" width="7" height="7" rx="1.5" />
              <rect x="14" y="3" width="7" height="7" rx="1.5" />
              <rect x="3" y="14" width="7" height="7" rx="1.5" />
              <rect x="14" y="14" width="7" height="7" rx="1.5" />
            </svg>
            <svg v-else viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7">
              <ellipse cx="12" cy="14" rx="9" ry="3.5" />
              <circle cx="12" cy="14" r="1.6" fill="currentColor" stroke="none" />
              <rect x="9.5" y="3" width="5" height="6" rx="1" />
              <path d="M4 14V9M20 14V9" />
            </svg>
          </span>
          <span class="type-text">
            <strong>{{ t.label }}</strong>
            <small>{{ t.desc }}</small>
          </span>
          <i class="tick">✓</i>
        </button>
      </div>

      <transition name="slide">
        <div v-if="settings.displayType === 'ring'" class="speed-row">
          <div class="speed-label">
            <strong>环形转速</strong>
            <small>数值越大，转得越慢</small>
          </div>
          <el-slider v-model="settings.ringPeriod" :min="20" :max="180" :step="5" class="speed-slider" />
          <span class="speed-val">{{ settings.ringPeriod }}s / 圈</span>
        </div>
      </transition>
    </div>

    <div class="toolbar">
      <span class="hint">荣誉与证书分别展示在前台「荣誉」页面</span>
      <div class="grow" />
      <el-button type="primary" :icon="Plus" @click="openCreate">新增{{ activeTab }}</el-button>
    </div>

    <div class="page-card">
      <el-tabs v-model="activeTab" class="level-tabs">
        <el-tab-pane v-for="lv in LEVELS" :key="lv.key" :name="lv.key">
          <template #label>
            <span class="tab-label">{{ lv.icon }} {{ lv.label }}<em>{{ counts[lv.key] }}</em></span>
          </template>
        </el-tab-pane>
      </el-tabs>

      <p class="level-hint">{{ current.hint }}</p>

      <el-table :data="rows" v-loading="loading" :empty-text="`暂无${activeTab}，点击右上角新增`">
        <el-table-column type="index" width="55" />
        <el-table-column prop="title" :label="activeTab === '证书' ? '证书名称' : '荣誉名称'" min-width="220" show-overflow-tooltip />
        <el-table-column prop="dateLabel" label="时间 / 说明" width="150" />
        <el-table-column prop="description" label="描述" min-width="260" show-overflow-tooltip />
        <el-table-column prop="sortOrder" label="排序" width="70" />
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button size="small" @click="openEdit(row)">编辑</el-button>
            <el-button size="small" text type="danger" @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog v-model="dialogVisible" :title="`${isNew ? '新增' : '编辑'}${form.level}`" width="560px">
      <el-form label-width="86px" label-position="left">
        <el-form-item label="类型">
          <el-radio-group v-model="form.level">
            <el-radio value="荣誉">荣誉</el-radio>
            <el-radio value="证书">证书</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item :label="form.level === '证书' ? '证书名称' : '荣誉名称'" required>
          <el-input v-model="form.title" maxlength="120" :placeholder="form.level === '证书' ? '如：机动车驾驶证 C1' : '如：国家励志奖学金'" />
        </el-form-item>
        <el-form-item label="时间 / 说明">
          <el-input v-model="form.dateLabel" :placeholder="form.level === '证书' ? '如：2023.06 / 长期有效' : '如：2022-2023 学年'" />
        </el-form-item>
        <el-form-item label="描述">
          <el-input v-model="form.description" type="textarea" :rows="3" :placeholder="form.level === '证书' ? '颁发机构、证书编号等（选填）' : '获奖级别、颁发单位等（选填）'" />
        </el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="form.sortOrder" :min="0" :max="999" />
          <span class="sort-tip">数字越小越靠前</span>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保 存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.hint {
  color: #9ca3af;
  font-size: 13px;
}

/* ===== 展示设置 ===== */
.display-card {
  margin-bottom: 16px;
}

.dc-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  flex-wrap: wrap;
}

.dc-head h3 {
  margin: 0;
  font-size: 16px;
  color: #1f2937;
}

.dc-head p {
  margin: 5px 0 0;
  font-size: 12.5px;
  color: #94a3b8;
}

.type-cards {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 12px;
  margin-top: 16px;
}

.type-card {
  position: relative;
  display: flex;
  align-items: flex-start;
  gap: 11px;
  padding: 13px 14px;
  border: 1px solid #e9edf5;
  border-radius: 12px;
  background: #fbfcff;
  text-align: left;
  cursor: pointer;
  transition: border-color 0.2s ease, background 0.2s ease, box-shadow 0.2s ease, transform 0.2s ease;
}

.type-card:hover {
  border-color: #c7d2fe;
  background: #fff;
  transform: translateY(-1px);
}

.type-card.on {
  border-color: #818cf8;
  background: #eef2ff;
  box-shadow: 0 0 0 1px #818cf8 inset;
}

.type-icon {
  flex: 0 0 38px;
  width: 38px;
  height: 38px;
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #fff;
  border: 1px solid #e8edf6;
  color: #6366f1;
  transition: background 0.2s ease, color 0.2s ease;
}

.type-icon svg {
  width: 20px;
  height: 20px;
}

.type-card.on .type-icon {
  background: #4f46e5;
  border-color: #4f46e5;
  color: #fff;
}

.type-text {
  min-width: 0;
  padding-right: 12px;
}

.type-text strong {
  display: block;
  font-size: 13.5px;
  color: #1f2937;
}

.type-text small {
  display: block;
  margin-top: 3px;
  font-size: 11.5px;
  line-height: 1.5;
  color: #94a3b8;
}

.tick {
  position: absolute;
  top: 10px;
  right: 10px;
  width: 16px;
  height: 16px;
  border-radius: 50%;
  background: #4f46e5;
  color: #fff;
  font-size: 10px;
  font-style: normal;
  display: none;
  align-items: center;
  justify-content: center;
}

.type-card.on .tick {
  display: flex;
}

.speed-row {
  display: flex;
  align-items: center;
  gap: 18px;
  margin-top: 16px;
  padding: 13px 16px;
  border: 1px dashed #dbe3fb;
  border-radius: 12px;
  background: #f8faff;
  flex-wrap: wrap;
}

.speed-label {
  min-width: 112px;
}

.speed-label strong {
  display: block;
  font-size: 13px;
  color: #1f2937;
}

.speed-label small {
  display: block;
  margin-top: 2px;
  font-size: 11.5px;
  color: #94a3b8;
}

.speed-slider {
  flex: 1;
  min-width: 220px;
}

.speed-val {
  font-family: 'JetBrains Mono', Consolas, monospace;
  font-size: 12.5px;
  color: #4338ca;
  background: #eef2ff;
  padding: 4px 10px;
  border-radius: 8px;
  white-space: nowrap;
}

.slide-enter-active,
.slide-leave-active {
  transition: opacity 0.2s ease, transform 0.2s ease;
}

.slide-enter-from,
.slide-leave-to {
  opacity: 0;
  transform: translateY(-5px);
}

/* ===== 列表 ===== */
.level-tabs :deep(.el-tabs__header) {
  margin-bottom: 10px;
}

.tab-label {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-size: 14px;
}

.tab-label em {
  font-style: normal;
  min-width: 18px;
  padding: 0 5px;
  border-radius: 9px;
  background: #eef2ff;
  color: #4338ca;
  font-size: 11px;
  line-height: 17px;
  text-align: center;
}

.level-hint {
  margin: 0 0 14px;
  color: #9ca3af;
  font-size: 12.5px;
}

.sort-tip {
  margin-left: 10px;
  color: #9ca3af;
  font-size: 12px;
}

@media (max-width: 900px) {
  .type-cards {
    grid-template-columns: 1fr;
  }
}
</style>
