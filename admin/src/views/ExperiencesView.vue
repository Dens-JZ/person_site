<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import { api } from '@/api/client'
import type { Education, WorkExperience } from '@/types'

const activeTab = ref('education')
const loading = ref(false)
const education = ref<Education[]>([])
const work = ref<WorkExperience[]>([])

async function load() {
  loading.value = true
  try {
    const [e, w] = await Promise.all([api.get<Education[]>('/api/admin/educations'), api.get<WorkExperience[]>('/api/admin/works')])
    education.value = e
    work.value = w
  } catch (e: any) {
    ElMessage.error(e.message)
  } finally {
    loading.value = false
  }
}

onMounted(load)

// ===== 教育经历 =====
const eduDialog = ref(false)
const eduForm = ref<Education>({ id: '', school: '', degree: '本科', major: '', period: '', note: '', sortOrder: 99 })
const eduIsNew = ref(true)

function openEduCreate() {
  eduForm.value = { id: '', school: '', degree: '本科', major: '', period: '', note: '', sortOrder: 99 }
  eduIsNew.value = true
  eduDialog.value = true
}

function openEduEdit(e: Education) {
  eduForm.value = { ...e }
  eduIsNew.value = false
  eduDialog.value = true
}

async function saveEdu() {
  if (!eduForm.value.school.trim()) {
    ElMessage.warning('学校不能为空')
    return
  }
  const payload = { ...eduForm.value, id: eduForm.value.id.trim() || `edu-${Date.now()}` }
  try {
    if (eduIsNew.value) await api.post('/api/admin/educations', payload)
    else await api.put(`/api/admin/educations/${eduForm.value.id}`, payload)
    ElMessage.success('已保存')
    eduDialog.value = false
    await load()
  } catch (e: any) {
    ElMessage.error(e.message)
  }
}

async function removeEdu(e: Education) {
  await ElMessageBox.confirm(`确定删除「${e.school}」吗？`, '删除确认', { type: 'warning' })
  await api.del(`/api/admin/educations/${e.id}`)
  ElMessage.success('已删除')
  await load()
}

// ===== 工作经历 =====
const workDialog = ref(false)
const workForm = ref<WorkExperience>({ id: '', company: '', role: '', period: '', description: '', sortOrder: 99 })
const workIsNew = ref(true)

function openWorkCreate() {
  workForm.value = { id: '', company: '', role: '', period: '', description: '', sortOrder: 99 }
  workIsNew.value = true
  workDialog.value = true
}

function openWorkEdit(w: WorkExperience) {
  workForm.value = { ...w }
  workIsNew.value = false
  workDialog.value = true
}

async function saveWork() {
  if (!workForm.value.company.trim()) {
    ElMessage.warning('公司不能为空')
    return
  }
  const payload = { ...workForm.value, id: workForm.value.id.trim() || `work-${Date.now()}` }
  try {
    if (workIsNew.value) await api.post('/api/admin/works', payload)
    else await api.put(`/api/admin/works/${workForm.value.id}`, payload)
    ElMessage.success('已保存')
    workDialog.value = false
    await load()
  } catch (e: any) {
    ElMessage.error(e.message)
  }
}

async function removeWork(w: WorkExperience) {
  await ElMessageBox.confirm(`确定删除「${w.company}」吗？`, '删除确认', { type: 'warning' })
  await api.del(`/api/admin/works/${w.id}`)
  ElMessage.success('已删除')
  await load()
}
</script>

<template>
  <div class="page-card">
    <el-tabs v-model="activeTab">
      <el-tab-pane label="🎓 教育经历" name="education">
        <div class="tab-actions">
          <el-button type="primary" size="small" :icon="Plus" @click="openEduCreate">新增教育经历</el-button>
        </div>
        <el-table :data="education" v-loading="loading">
          <el-table-column prop="school" label="学校" min-width="160" />
          <el-table-column prop="degree" label="学历" width="90">
            <template #default="{ row }">
              <el-tag size="small">{{ row.degree }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="major" label="专业" min-width="130" />
          <el-table-column prop="period" label="时间" width="150" />
          <el-table-column prop="note" label="备注" min-width="200" show-overflow-tooltip />
          <el-table-column label="操作" width="140" fixed="right">
            <template #default="{ row }">
              <el-button size="small" @click="openEduEdit(row)">编辑</el-button>
              <el-button size="small" text type="danger" @click="removeEdu(row)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>

      <el-tab-pane label="💼 工作经历" name="work">
        <div class="tab-actions">
          <el-button type="primary" size="small" :icon="Plus" @click="openWorkCreate">新增工作经历</el-button>
        </div>
        <el-table :data="work" v-loading="loading">
          <el-table-column prop="company" label="公司" min-width="180" />
          <el-table-column prop="role" label="角色" min-width="140" />
          <el-table-column prop="period" label="时间" width="150" />
          <el-table-column prop="description" label="描述" min-width="220" show-overflow-tooltip />
          <el-table-column label="操作" width="140" fixed="right">
            <template #default="{ row }">
              <el-button size="small" @click="openWorkEdit(row)">编辑</el-button>
              <el-button size="small" text type="danger" @click="removeWork(row)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>
    </el-tabs>

    <el-dialog v-model="eduDialog" :title="eduIsNew ? '新增教育经历' : '编辑教育经历'" width="540px">
      <el-form label-width="70px" label-position="left">
        <el-form-item label="学校" required><el-input v-model="eduForm.school" /></el-form-item>
        <el-form-item label="学历">
          <el-radio-group v-model="eduForm.degree">
            <el-radio v-for="d in ['本科', '大专', '中专', '硕士', '高中']" :key="d" :value="d">{{ d }}</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="专业"><el-input v-model="eduForm.major" /></el-form-item>
        <el-form-item label="时间"><el-input v-model="eduForm.period" placeholder="2019.09 - 2023.06" /></el-form-item>
        <el-form-item label="备注"><el-input v-model="eduForm.note" type="textarea" :rows="2" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="eduDialog = false">取消</el-button>
        <el-button type="primary" @click="saveEdu">保 存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="workDialog" :title="workIsNew ? '新增工作经历' : '编辑工作经历'" width="540px">
      <el-form label-width="70px" label-position="left">
        <el-form-item label="公司" required><el-input v-model="workForm.company" /></el-form-item>
        <el-form-item label="角色"><el-input v-model="workForm.role" /></el-form-item>
        <el-form-item label="时间"><el-input v-model="workForm.period" placeholder="2026.03 - 至今" /></el-form-item>
        <el-form-item label="描述"><el-input v-model="workForm.description" type="textarea" :rows="3" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="workDialog = false">取消</el-button>
        <el-button type="primary" @click="saveWork">保 存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.tab-actions {
  display: flex;
  justify-content: flex-end;
  margin-bottom: 12px;
}
</style>
