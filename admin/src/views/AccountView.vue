<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { api, auth } from '@/api/client'
import { adminBrand } from '@/stores/brand'
import { setAccountName } from '@/stores/account'

interface AccountInfo {
  username: string
  nickname: string
}

const router = useRouter()

const loading = ref(false)
const savingProfile = ref(false)
const savingPassword = ref(false)
const username = ref('')
const nickname = ref('')
const pwd = reactive({ old: '', next: '', confirm: '' })

const displayNickname = computed(() => nickname.value.trim() || username.value || '管理员')
const initial = computed(() => displayNickname.value.slice(0, 1).toUpperCase())

async function load() {
  loading.value = true
  try {
    const data = await api.get<AccountInfo>('/api/admin/account')
    username.value = data?.username ?? ''
    nickname.value = data?.nickname ?? ''
    setAccountName(nickname.value || username.value)
  } catch (e: any) {
    ElMessage.error(e.message)
  } finally {
    loading.value = false
  }
}

async function saveProfile() {
  const value = nickname.value.trim()
  if (!value) {
    ElMessage.warning('昵称不能为空')
    return
  }
  if (value.length > 30) {
    ElMessage.warning('昵称不能超过 30 个字符')
    return
  }
  savingProfile.value = true
  try {
    const data = await api.put<AccountInfo>('/api/admin/account/profile', { nickname: value })
    nickname.value = data?.nickname ?? value
    setAccountName(nickname.value)
    ElMessage.success('昵称已更新')
  } catch (e: any) {
    ElMessage.error(e.message)
  } finally {
    savingProfile.value = false
  }
}

async function savePassword() {
  if (!pwd.old) {
    ElMessage.warning('请输入原密码')
    return
  }
  if (pwd.next.length < 6) {
    ElMessage.warning('新密码至少 6 位')
    return
  }
  if (pwd.next !== pwd.confirm) {
    ElMessage.warning('两次输入的新密码不一致')
    return
  }
  if (pwd.next === pwd.old) {
    ElMessage.warning('新密码不能与原密码相同')
    return
  }
  savingPassword.value = true
  try {
    await api.put('/api/admin/account/password', {
      oldPassword: pwd.old,
      newPassword: pwd.next,
    })
    ElMessage.success('密码已修改，请使用新密码重新登录')
    auth.clear()
    router.replace('/login')
  } catch (e: any) {
    ElMessage.error(e.message)
  } finally {
    savingPassword.value = false
  }
}

onMounted(load)
</script>

<template>
  <div class="account-page">
    <div class="page-card" v-loading="loading">
      <div class="card-head">
        <h3>账号信息</h3>
        <p>昵称会显示在后台顶栏和用户头像旁；用户名用于登录，不可修改。</p>
      </div>

      <div class="avatar-row">
        <img v-if="adminBrand.avatarImage" class="avatar-img" :src="adminBrand.avatarImage" alt="头像" />
        <span v-else class="avatar-fallback">{{ initial }}</span>
        <div class="avatar-meta">
          <strong>{{ displayNickname }}</strong>
          <small>@{{ username }}</small>
        </div>
        <span class="avatar-tip">头像来自「站点配置 → 个人头像」</span>
      </div>

      <el-form label-width="90px" label-position="left">
        <el-form-item label="用户名">
          <el-input :model-value="username" disabled style="max-width: 280px" />
        </el-form-item>
        <el-form-item label="昵称">
          <el-input
            v-model="nickname"
            maxlength="30"
            show-word-limit
            placeholder="请输入昵称"
            style="max-width: 320px"
          />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :loading="savingProfile" @click="saveProfile">保存昵称</el-button>
        </el-form-item>
      </el-form>
    </div>

    <div class="page-card">
      <div class="card-head">
        <h3>修改密码</h3>
        <p>为了安全，修改成功后当前登录会退出，需要使用新密码重新登录。</p>
      </div>

      <el-form label-width="90px" label-position="left" class="password-form" @submit.prevent="savePassword">
        <el-form-item label="原密码">
          <el-input
            v-model="pwd.old"
            type="password"
            show-password
            autocomplete="current-password"
            placeholder="请输入当前密码"
            style="max-width: 320px"
          />
        </el-form-item>
        <el-form-item label="新密码">
          <el-input
            v-model="pwd.next"
            type="password"
            show-password
            autocomplete="new-password"
            placeholder="至少 6 位"
            style="max-width: 320px"
          />
        </el-form-item>
        <el-form-item label="确认新密码">
          <el-input
            v-model="pwd.confirm"
            type="password"
            show-password
            autocomplete="new-password"
            placeholder="再次输入新密码"
            style="max-width: 320px"
            @keyup.enter="savePassword"
          />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :loading="savingPassword" @click="savePassword">修改密码</el-button>
        </el-form-item>
      </el-form>

      <p class="security-tip">建议使用字母 + 数字 + 符号的组合，避免与其他网站使用相同密码。</p>
    </div>
  </div>
</template>

<style scoped>
.account-page {
  display: grid;
  gap: 16px;
  max-width: 860px;
}

.card-head h3 {
  margin: 0;
  font-size: 16px;
  color: #1f2937;
}

.card-head p {
  margin: 6px 0 0;
  font-size: 12.5px;
  line-height: 1.7;
  color: #94a3b8;
}

.avatar-row {
  display: flex;
  align-items: center;
  gap: 12px;
  margin: 18px 0 6px;
  padding: 14px 16px;
  border: 1px solid #eef1f7;
  border-radius: 12px;
  background: #fbfcff;
  flex-wrap: wrap;
}

.avatar-img {
  width: 46px;
  height: 46px;
  border-radius: 50%;
  object-fit: cover;
  border: 1px solid #e8edf6;
  box-shadow: 0 4px 12px rgba(15, 23, 42, 0.08);
}

.avatar-fallback {
  width: 46px;
  height: 46px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #6366f1, #a78bfa);
  color: #fff;
  font-size: 18px;
  font-weight: 700;
  box-shadow: 0 6px 14px rgba(99, 102, 241, 0.22);
}

.avatar-meta {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.avatar-meta strong {
  font-size: 14px;
  color: #1f2937;
}

.avatar-meta small {
  font-size: 11.5px;
  color: #94a3b8;
}

.avatar-tip {
  margin-left: auto;
  font-size: 11.5px;
  color: #b0bacb;
}

.account-page :deep(.el-form-item) {
  margin-bottom: 16px;
}

.password-form {
  margin-top: 18px;
}

.security-tip {
  margin: 0;
  padding: 10px 14px;
  border-radius: 10px;
  background: #f8faff;
  color: #94a3b8;
  font-size: 12px;
  line-height: 1.6;
}

@media (max-width: 640px) {
  .avatar-tip {
    margin-left: 0;
    width: 100%;
  }
}
</style>
