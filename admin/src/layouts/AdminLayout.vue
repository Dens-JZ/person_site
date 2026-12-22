<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { DataAnalysis, Document, Picture, Trophy, Briefcase, MagicStick, Setting, Back, Link, CollectionTag, User, Guide } from '@element-plus/icons-vue'
import { auth } from '@/api/client'
import { siteUrl } from '@/utils/siteUrl'
import { adminBrand, loadAdminBrand } from '@/stores/brand'
import { accountName, refreshAccountName } from '@/stores/account'

const route = useRoute()
const router = useRouter()

const menus = [
  { path: '/dashboard', label: '仪表盘', icon: DataAnalysis },
  { path: '/articles', label: '文章管理', icon: Document },
  { path: '/projects', label: '项目管理', icon: Picture },
  { path: '/skill-icons', label: '技能图标', icon: CollectionTag },
  { path: '/honors', label: '荣誉证书', icon: Trophy },
  { path: '/experiences', label: '经历管理', icon: Briefcase },
  { path: '/skills', label: '技能管理', icon: MagicStick },
  { path: '/career', label: '规划', icon: Guide },
  { path: '/config', label: '站点配置', icon: Setting },
  { path: '/footer-links', label: '底部链接', icon: Link },
  { path: '/account', label: '账号设置', icon: User },
]

const activeMenu = computed(() => {
  const p = route.path
  if (p.startsWith('/articles')) return '/articles'
  if (p.startsWith('/projects')) return '/projects'
  return p
})

const userName = computed(() => accountName.value || '管理员')
const userInitial = computed(() => userName.value.slice(0, 1).toUpperCase())

const logoError = ref(false)
const avatarError = ref(false)
watch(() => adminBrand.value.logoImage, () => (logoError.value = false))
watch(() => adminBrand.value.avatarImage, () => (avatarError.value = false))

onMounted(() => {
  void loadAdminBrand()
  refreshAccountName()
})

function logout() {
  ElMessageBox.confirm('确定退出登录吗？', '提示', { type: 'warning' })
    .then(() => {
      auth.clear()
      router.push('/login')
    })
    .catch(() => {})
}

function goFront() {
  window.open(siteUrl(), '_blank')
}
</script>

<template>
  <div class="admin-layout">
    <aside class="sidebar">
      <div class="logo">
        <img
          v-if="adminBrand.logoImage && !logoError"
          class="logo-img"
          :src="adminBrand.logoImage"
          alt="站点 Logo"
          @error="logoError = true"
        />
        <span v-else class="logo-badge">{{ adminBrand.logoText || 'D' }}</span>
        <div class="logo-text">
          <strong>内容管理后台</strong>
          <small>{{ adminBrand.name }}的个人网站</small>
        </div>
      </div>

      <el-menu
        class="menu"
        :default-active="activeMenu"
        background-color="#ffffff"
        text-color="#64748b"
        active-text-color="#4338ca"
        router
      >
        <el-menu-item v-for="m in menus" :key="m.path" :index="m.path">
          <el-icon><component :is="m.icon" /></el-icon>
          <span>{{ m.label }}</span>
        </el-menu-item>
      </el-menu>

      <div class="sidebar-foot">
        <el-button :icon="Link" text class="front-link" @click="goFront">访问前台站点</el-button>
        <span class="version">CONTENT STUDIO · v0.1</span>
      </div>
    </aside>

    <div class="main-area">
      <header class="topbar">
        <div class="topbar-left">
          <span class="topbar-kicker">CONTENT STUDIO</span>
          <strong class="topbar-title">{{ route.meta.title || '仪表盘' }}</strong>
        </div>
        <div class="topbar-right">
          <span class="user-chip">
            <img
              v-if="adminBrand.avatarImage && !avatarError"
              class="user-avatar-img"
              :src="adminBrand.avatarImage"
              alt="用户头像"
              @error="avatarError = true"
            />
            <span v-else class="user-avatar">{{ userInitial }}</span>
            {{ userName }}
          </span>
          <el-button :icon="Back" link class="top-action" @click="goFront">回前台</el-button>
          <el-button text type="danger" class="top-action" @click="logout">退出登录</el-button>
        </div>
      </header>

      <main class="content">
        <router-view v-slot="{ Component, route: current }">
          <transition name="page" mode="out-in">
            <component :is="Component" :key="current.path" />
          </transition>
        </router-view>
      </main>
    </div>
  </div>
</template>

<style scoped>
.admin-layout {
  display: flex;
  min-height: 100vh;
}

/* ================= 侧边栏（浅色） ================= */
.sidebar {
  width: 232px;
  flex-shrink: 0;
  background: linear-gradient(180deg, #ffffff 0%, #fbfcff 100%);
  border-right: 1px solid var(--admin-border);
  display: flex;
  flex-direction: column;
  position: sticky;
  top: 0;
  height: 100vh;
}

.logo {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 20px 18px 16px;
}

.logo-badge {
  width: 38px;
  height: 38px;
  border-radius: 11px;
  background: linear-gradient(135deg, #6366f1, #8b5cf6);
  color: #fff;
  font-family: Georgia, serif;
  font-size: 19px;
  font-weight: 700;
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 6px 14px rgba(99, 102, 241, 0.28);
  transition: transform 0.3s ease, box-shadow 0.3s ease;
}

.logo-img {
  width: 38px;
  height: 38px;
  border-radius: 11px;
  object-fit: cover;
  flex-shrink: 0;
  box-shadow: 0 6px 14px rgba(99, 102, 241, 0.28);
  transition: transform 0.3s ease, box-shadow 0.3s ease;
}

.logo:hover .logo-badge,
.logo:hover .logo-img {
  transform: rotate(-6deg) scale(1.04);
  box-shadow: 0 8px 18px rgba(99, 102, 241, 0.36);
}

.logo-text strong {
  display: block;
  color: #111827;
  font-size: 14.5px;
  letter-spacing: 0.01em;
}

.logo-text small {
  color: #94a3b8;
  font-size: 11px;
}

.menu {
  border-right: none;
  flex: 1;
  padding: 6px 0;
  background: transparent;
}

.menu :deep(.el-menu-item) {
  position: relative;
  height: 42px;
  line-height: 42px;
  margin: 3px 12px;
  border-radius: 9px;
  transition: background 0.2s ease, color 0.2s ease, transform 0.2s ease;
}

.menu :deep(.el-menu-item:hover) {
  background: #f3f6fd;
  color: #334155;
}

.menu :deep(.el-menu-item.is-active) {
  background: linear-gradient(90deg, #eef2ff, #f5f3ff);
  color: #4338ca;
  font-weight: 600;
}

.menu :deep(.el-menu-item.is-active::before) {
  content: '';
  position: absolute;
  left: 0;
  top: 50%;
  width: 3px;
  height: 18px;
  border-radius: 0 3px 3px 0;
  background: #4f46e5;
  transform: translateY(-50%);
  animation: bar-in 0.24s ease-out both;
}

@keyframes bar-in {
  from { height: 0; opacity: 0; }
  to { height: 18px; opacity: 1; }
}

.sidebar-foot {
  padding: 12px 12px 16px;
  border-top: 1px solid #f1f4fa;
}

.front-link {
  width: 100%;
  justify-content: flex-start;
  color: #64748b;
}

.front-link:hover {
  color: #4f46e5;
  background: #f5f7ff;
}

.version {
  display: block;
  margin-top: 8px;
  padding-left: 8px;
  font-family: 'JetBrains Mono', Consolas, monospace;
  font-size: 9px;
  letter-spacing: 0.16em;
  color: #c2cad8;
}

/* ================= 主区域 ================= */
.main-area {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
}

.topbar {
  height: 62px;
  padding: 0 24px;
  background: rgba(255, 255, 255, 0.8);
  backdrop-filter: blur(14px);
  -webkit-backdrop-filter: blur(14px);
  border-bottom: 1px solid var(--admin-border);
  display: flex;
  align-items: center;
  justify-content: space-between;
  position: sticky;
  top: 0;
  z-index: 10;
}

.topbar-left {
  display: flex;
  flex-direction: column;
  line-height: 1.15;
  min-width: 0;
}

.topbar-kicker {
  font-family: 'JetBrains Mono', Consolas, monospace;
  font-size: 9px;
  letter-spacing: 0.22em;
  color: #a8b2c5;
}

.topbar-title {
  font-size: 15px;
  color: #1f2937;
  letter-spacing: 0.01em;
}

.topbar-right {
  display: flex;
  align-items: center;
  gap: 12px;
}

.user-chip {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 3px 12px 3px 4px;
  background: #f5f7fc;
  border: 1px solid #e8edf6;
  border-radius: 999px;
  font-size: 12.5px;
  color: #475569;
  transition: background 0.2s ease, border-color 0.2s ease;
}

.user-chip:hover {
  background: #eef2ff;
  border-color: #dbe3fb;
}

.user-avatar {
  width: 24px;
  height: 24px;
  border-radius: 50%;
  background: linear-gradient(135deg, #6366f1, #a78bfa);
  color: #fff;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-size: 11px;
  font-weight: 700;
}

.user-avatar-img {
  width: 24px;
  height: 24px;
  border-radius: 50%;
  object-fit: cover;
  flex-shrink: 0;
  border: 1px solid #e8edf6;
}

.top-action {
  color: #64748b;
}

.top-action:hover {
  color: #4f46e5;
}

.content {
  flex: 1;
  width: 100%;
  max-width: 1440px;
  margin: 0 auto;
  padding: 24px;
}

/* ================= 页面切换动效 ================= */
.page-enter-active,
.page-leave-active {
  transition: opacity 0.22s ease, transform 0.22s ease;
}

.page-enter-from {
  opacity: 0;
  transform: translateY(10px);
}

.page-leave-to {
  opacity: 0;
  transform: translateY(-4px);
}

@media (max-width: 900px) {
  .sidebar {
    width: 64px;
  }

  .logo {
    justify-content: center;
    padding: 16px 0;
  }

  .logo-text,
  .menu :deep(.el-menu-item span),
  .sidebar-foot,
  .topbar-kicker {
    display: none;
  }

  .menu :deep(.el-menu-item) {
    justify-content: center;
    padding: 0 !important;
    margin: 3px 8px;
  }

  .menu :deep(.el-menu-item.is-active::before) {
    display: none;
  }

  .topbar {
    padding: 0 14px;
  }

  .content {
    padding: 14px;
  }

  .user-chip {
    padding-right: 8px;
  }
}
</style>
