<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Lock, User } from '@element-plus/icons-vue'
import { api, auth } from '@/api/client'
import { siteUrl } from '@/utils/siteUrl'
import Mascot from '@/components/Mascot.vue'

const router = useRouter()
const form = ref({ username: 'admin', password: '' })
const loading = ref(false)

onMounted(() => {
  // 已登录直接进工作台（token 失效时由首个请求的 401 兜底回登录页）
  if (auth.token()) router.replace('/dashboard')
})

async function submit() {
  if (!form.value.username.trim() || !form.value.password) {
    ElMessage.warning('请输入用户名和密码')
    return
  }
  loading.value = true
  try {
    const res = await api.post<{ token: string; name: string }>('/api/auth/login', {
      username: form.value.username.trim(),
      password: form.value.password,
    })
    auth.save(res.token, res.name)
    ElMessage.success('欢迎回来，' + res.name)
    router.push('/dashboard')
  } catch (e: any) {
    ElMessage.error(e.message || '登录失败')
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="login-page">
    <!-- 左：品牌 + 桌面小伙伴 -->
    <section class="showcase">
      <div class="brand">
        <p class="eyebrow">PERSONAL SITE · CONTENT STUDIO</p>
        <h1 class="display">Person <span>Site</span></h1>
        <p class="brand-cn">个人网站 · 内容管理工作室</p>
        <p class="intro">把想法写下来，让今天有迹可循。</p>
      </div>

      <div class="mascot-wrap">
        <div class="bubble-wrap">
          <div class="bubble">在的，今天写点什么？</div>
        </div>
        <Mascot />
      </div>
    </section>

    <!-- 右：悬浮登录卡 -->
    <section class="panel">
      <div class="login-card">
        <p class="kicker">SIGN IN</p>
        <h2>登录后台</h2>
        <p class="sub">使用管理员账号继续</p>

        <el-form class="login-form" @submit.prevent="submit">
          <label class="field-label" for="login-username">用户名</label>
          <el-form-item>
            <el-input
              id="login-username"
              v-model="form.username"
              size="large"
              placeholder="请输入用户名"
              autocomplete="username"
              :prefix-icon="User"
            />
          </el-form-item>

          <label class="field-label" for="login-password">密码</label>
          <el-form-item>
            <el-input
              id="login-password"
              v-model="form.password"
              type="password"
              size="large"
              placeholder="请输入密码"
              show-password
              autocomplete="current-password"
              :prefix-icon="Lock"
              @keyup.enter="submit"
            />
          </el-form-item>

          <el-button class="submit" type="primary" size="large" :loading="loading" native-type="submit">
            进入工作台<span class="arrow">→</span>
          </el-button>
        </el-form>

        <div class="panel-foot">
          <span class="mono">© 2026 Person Site</span>
          <a class="front-link" :href="siteUrl()">访问前台 ↗</a>
        </div>
      </div>
    </section>
  </div>
</template>

<style scoped>
@font-face {
  font-family: 'Cinzel';
  font-style: normal;
  font-weight: 600;
  font-display: swap;
  src: url('../assets/fonts/cinzel-600.woff2') format('woff2');
}

@font-face {
  font-family: 'Cinzel';
  font-style: normal;
  font-weight: 700;
  font-display: swap;
  src: url('../assets/fonts/cinzel-700.woff2') format('woff2');
}

/* 单一浅色背景：无紫色、无网格 */
.login-page {
  position: relative;
  min-height: 100vh;
  display: grid;
  grid-template-columns: minmax(0, 1.1fr) minmax(420px, 0.9fr);
  overflow-x: clip;
  background:
    radial-gradient(900px 520px at 70% -10%, #ffffff 0%, rgba(255, 255, 255, 0) 60%),
    linear-gradient(180deg, #fbfcff 0%, #f5f8fc 58%, #f2f6fb 100%);
}

/* ================= 左侧展示区 ================= */
.showcase {
  position: relative;
  display: flex;
  flex-direction: column;
  justify-content: center;
  min-width: 0;
  padding: 48px clamp(32px, 5vw, 84px);
}

.brand {
  animation: login-rise 0.65s cubic-bezier(0.22, 0.61, 0.36, 1) both;
}

.eyebrow {
  margin: 0 0 18px;
  font-family: 'JetBrains Mono', Consolas, monospace;
  font-size: 10.5px;
  letter-spacing: 0.26em;
  color: #9aa7bd;
}

.display {
  margin: 0;
  font-family: 'Cinzel', Georgia, 'Times New Roman', serif;
  font-weight: 600;
  font-size: clamp(38px, 4.2vw, 62px);
  line-height: 1.05;
  letter-spacing: 0.02em;
  text-transform: uppercase;
  color: #1f2937;
}

.display span {
  color: transparent;
  -webkit-text-stroke: 1px rgba(31, 41, 55, 0.4);
}

.brand-cn {
  margin: 18px 0 0;
  font-size: 14.5px;
  letter-spacing: 0.06em;
  color: #475569;
}

.intro {
  margin: 10px 0 0;
  font-size: 13px;
  line-height: 1.9;
  color: #7c899e;
}

/* ================= 小伙伴 ================= */
.mascot-wrap {
  position: relative;
  width: min(100%, 440px);
  margin: 26px auto 0;
  animation: login-rise 0.8s cubic-bezier(0.22, 0.61, 0.36, 1) 0.12s both;
}

.bubble-wrap {
  position: absolute;
  top: 2%;
  right: 0;
  z-index: 2;
  animation: bubble-bob 4.2s ease-in-out 1.2s infinite;
}

.bubble {
  position: relative;
  padding: 9px 14px;
  background: #fff;
  border: 1px solid #e8edf5;
  border-radius: 14px 14px 14px 4px;
  box-shadow: 0 10px 26px rgba(15, 23, 42, 0.08);
  font-size: 12.5px;
  color: #475569;
  white-space: nowrap;
  animation: bubble-in 0.5s cubic-bezier(0.22, 0.61, 0.36, 1) 0.7s both;
}

.bubble::after {
  content: '';
  position: absolute;
  left: 12px;
  bottom: -5px;
  width: 9px;
  height: 9px;
  background: #fff;
  border-right: 1px solid #e8edf5;
  border-bottom: 1px solid #e8edf5;
  transform: rotate(45deg);
}

@keyframes bubble-in {
  from { opacity: 0; transform: translateY(8px) scale(0.96); }
  to { opacity: 1; transform: translateY(0) scale(1); }
}

@keyframes bubble-bob {
  0%, 100% { transform: translateY(0); }
  50% { transform: translateY(-4px); }
}

@keyframes login-rise {
  from { opacity: 0; transform: translateY(16px); }
  to { opacity: 1; transform: translateY(0); }
}

/* ================= 右侧悬浮登录卡 ================= */
.panel {
  display: flex;
  align-items: center;
  justify-content: center;
  min-width: 0;
  padding: 48px clamp(24px, 4vw, 64px);
}

.login-card {
  width: 100%;
  max-width: 396px;
  background: #ffffff;
  border: 1px solid #eef1f7;
  border-radius: 24px;
  padding: 40px 38px 28px;
  box-shadow:
    0 32px 80px rgba(15, 23, 42, 0.1),
    0 2px 8px rgba(15, 23, 42, 0.04);
  animation: card-pop 0.7s cubic-bezier(0.22, 0.61, 0.36, 1) 0.16s both;
}

@keyframes card-pop {
  from { opacity: 0; transform: translateY(20px) scale(0.98); }
  to { opacity: 1; transform: translateY(0) scale(1); }
}

.kicker {
  margin: 0 0 12px;
  font-family: 'JetBrains Mono', Consolas, monospace;
  font-size: 10px;
  letter-spacing: 0.3em;
  color: #9aa7bd;
}

.login-card h2 {
  margin: 0;
  font-size: 28px;
  letter-spacing: -0.02em;
  color: #14181f;
}

.sub {
  margin: 8px 0 30px;
  color: #7c899e;
  font-size: 13.5px;
}

.field-label {
  display: block;
  margin-bottom: 2px;
  font-size: 12px;
  letter-spacing: 0.02em;
  color: #64748b;
}

.login-form :deep(.el-form-item) {
  margin-bottom: 22px;
}

.login-form :deep(.el-input__wrapper) {
  background: transparent;
  box-shadow: none;
  border-bottom: 1px solid #dbe3ee;
  border-radius: 0;
  padding: 8px 0;
  transition: border-color 0.18s ease;
}

.login-form :deep(.el-input__wrapper:hover),
.login-form :deep(.el-input__wrapper.is-focus) {
  box-shadow: none;
  border-bottom-color: #4f46e5;
}

.login-form :deep(.el-input__inner) {
  font-size: 15px;
  color: #14181f;
}

.login-form :deep(.el-input__inner::placeholder) {
  color: #b3bdcb;
}

.login-form :deep(.el-input__prefix),
.login-form :deep(.el-input__suffix) {
  color: #a3aec0;
}

.submit {
  width: 100%;
  height: 46px;
  margin-top: 6px;
  border: none;
  border-radius: 10px;
  background: #4f46e5;
  letter-spacing: 0.06em;
  font-size: 14px;
  box-shadow: 0 8px 20px rgba(79, 70, 229, 0.24);
  transition: background 0.2s ease, box-shadow 0.2s ease, transform 0.2s ease;
}

.submit:hover,
.submit:focus {
  background: #4338ca;
  box-shadow: 0 10px 26px rgba(79, 70, 229, 0.32);
}

.arrow {
  margin-left: 8px;
  font-family: 'JetBrains Mono', Consolas, monospace;
}

.panel-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 32px;
  padding-top: 16px;
  border-top: 1px solid #eef1f7;
}

.mono {
  font-family: 'JetBrains Mono', Consolas, monospace;
  font-size: 10px;
  letter-spacing: 0.14em;
  color: #a4aec0;
}

.front-link {
  color: #64748b;
  font-size: 12.5px;
  text-decoration: none;
}

.front-link:hover {
  color: #4f46e5;
}

/* ================= 响应式 ================= */
@media (max-width: 960px) {
  .login-page {
    grid-template-columns: 1fr;
  }

  .showcase {
    padding: 32px 26px 0;
  }

  .display {
    font-size: clamp(24px, 7vw, 36px);
  }

  .mascot-wrap {
    width: min(100%, 300px);
    margin-top: 8px;
  }

  .bubble {
    font-size: 11.5px;
    white-space: normal;
  }

  .panel {
    padding: 26px 20px 42px;
  }

  .login-card {
    padding: 32px 26px 24px;
  }
}

@media (max-width: 560px) {
  .intro {
    display: none;
  }

  .mascot-wrap {
    width: min(100%, 240px);
  }

  .bubble-wrap {
    right: -6px;
  }
}
</style>
