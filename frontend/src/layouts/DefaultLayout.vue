<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { profile, footerLinks } from '@/stores/portfolio'

const route = useRoute()
const router = useRouter()

const navs = [
  { path: '/', label: '首页' },
  { path: '/honor', label: '荣誉' },
  { path: '/career', label: '规划' },
  { path: '/project', label: '项目' },
  { path: '/blog', label: '博客' },
]

const activePath = computed(() => {
  const path = route.path
  if (path.startsWith('/project')) return '/project'
  if (path.startsWith('/blog')) return '/blog'
  return path
})

/** 是否首页：首页导航透明融入 Hero 动效区，其他页面白底 */
const isHome = computed(() => route.path === '/')

/** 页面滚动后导航吸顶变白底（tgneo 同款行为） */
const scrolled = ref(false)
function onScroll() {
  scrolled.value = window.scrollY > 40
}
onMounted(() => {
  window.addEventListener('scroll', onScroll, { passive: true })
  onScroll()
})
onBeforeUnmount(() => window.removeEventListener('scroll', onScroll))

const navbarSolid = computed(() => !isHome.value || scrolled.value)

/** 回到顶部 */
function scrollTop() {
  window.scrollTo({ top: 0, behavior: 'smooth' })
}

/* ===== 联系我悬浮面板 ===== */
const contactOpen = ref(false)
let contactCloseTimer: number | undefined

function openContactPanel() {
  if (contactCloseTimer) window.clearTimeout(contactCloseTimer)
  contactOpen.value = true
}

/** 移出后延迟收起（防抖，避免鼠标在胶囊与面板间移动时闪烁） */
function scheduleCloseContact() {
  if (contactCloseTimer) window.clearTimeout(contactCloseTimer)
  contactCloseTimer = window.setTimeout(() => {
    contactOpen.value = false
  }, 180)
}

/** 点击切换（兼容触屏设备无 hover 的场景） */
function toggleContactPanel() {
  contactOpen.value = !contactOpen.value
}

onBeforeUnmount(() => {
  if (contactCloseTimer) window.clearTimeout(contactCloseTimer)
})

function copyEmail() {
  navigator.clipboard?.writeText(profile.value.contact.email)
  ElMessage.success('邮箱已复制到剪贴板')
}

function copyPhone() {
  if (!profile.value.contact.phone) return
  navigator.clipboard?.writeText(profile.value.contact.phone)
  ElMessage.success('电话已复制到剪贴板')
}

/** 扫码联系 / 关注 */
const QR_META = [
  { key: 'wechat', label: '微信', hint: '打开微信扫一扫，添加好友', color: '#22c55e' },
  { key: 'douyin', label: '抖音', hint: '打开抖音扫一扫，关注我', color: '#1f2937' },
  { key: 'xiaohongshu', label: '小红书', hint: '打开小红书扫一扫，关注我', color: '#ef4444' },
] as const

type QrMeta = (typeof QR_META)[number]
const qrPreview = ref<(QrMeta & { src: string }) | null>(null)
const qrPreviewVisible = computed({
  get: () => !!qrPreview.value,
  set: (v: boolean) => {
    if (!v) qrPreview.value = null
  },
})

function openQrPreview(q: QrMeta) {
  const src = profile.value.qrCodes[q.key]
  if (!src) {
    ElMessage.info('该二维码暂未上传')
    return
  }
  qrPreview.value = { ...q, src }
}

/** 公安备案查验链接：从备案号中提取数字编码（规范要求链接到公安部查验页） */
const policeUrl = computed(() => {
  const code = profile.value.beianPolice?.match(/\d{6,}/)?.[0]
  return code
    ? `https://beian.mps.gov.cn/#/query/webSearch?code=${code}`
    : 'https://beian.mps.gov.cn/'
})
</script>

<template>
  <div class="layout">
    <!-- 顶部导航：透明融入 Hero 动效区，滚动后吸顶变白底 -->
    <header class="navbar" :class="{ solid: navbarSolid }">
      <div class="navbar-inner">
        <div class="brand" @click="router.push('/')">
          <img v-if="profile.logoImage" class="brand-logo-img" :src="profile.logoImage" alt="Logo" />
          <span v-else class="brand-logo">{{ profile.logoText }}</span>
          <div class="brand-text">
            <strong>{{ profile.name }}的个人网站</strong>
            <small>{{ profile.motto }}</small>
          </div>
        </div>

        <nav class="nav">
          <router-link
            v-for="n in navs"
            :key="n.path"
            :to="n.path"
            class="nav-item"
            :class="{ active: activePath === n.path }"
          >
            {{ n.label }}
          </router-link>
        </nav>
      </div>
    </header>

    <main class="main" :class="{ offset: !isHome, paper: !isHome }">
      <router-view />
    </main>

    <footer class="footer">
      <div class="footer-inner">
        <div class="footer-brand">
          <img v-if="profile.logoImage" class="brand-logo-img small" :src="profile.logoImage" alt="Logo" />
          <span v-else class="brand-logo small">{{ profile.logoText }}</span>
          <div>
            <strong class="footer-brand-name">Deng Jinzhang’s Personal Website</strong>
            <p>{{ profile.copyright }}</p>
            <p class="footer-links">
              <el-link href="https://beian.miit.gov.cn" target="_blank" type="info">{{ profile.beian }}</el-link>
              <template v-if="profile.beianPolice">
                <el-divider direction="vertical" />
                <a class="beian-police" :href="policeUrl" target="_blank" rel="noopener" title="公安备案信息查询">
                  <img class="police-badge" src="/police-badge.png" alt="公安备案" />
                  <span>{{ profile.beianPolice }}</span>
                </a>
              </template>
            </p>
          </div>
        </div>

        <!-- 单行链接条：分组标题 / 链接均可在后台配置 -->
        <div v-if="footerLinks.length" class="footer-linkbar">
          <template v-for="(g, gi) in footerLinks" :key="g.title">
            <span v-if="gi > 0" class="linkbar-sep">·</span>
            <span class="linkbar-label">{{ g.title }}</span>
            <a
              v-for="l in g.links"
              :key="l.label"
              class="footer-link"
              :href="l.url"
              target="_blank"
              rel="noopener"
            >
              <svg v-if="l.icon === 'github'" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true">
                <path
                  d="M12 .297c-6.63 0-12 5.373-12 12 0 5.303 3.438 9.8 8.205 11.385.6.113.82-.258.82-.577 0-.285-.01-1.04-.015-2.04-3.338.724-4.042-1.61-4.042-1.61C4.422 18.07 3.633 17.7 3.633 17.7c-1.087-.744.084-.729.084-.729 1.205.084 1.838 1.236 1.838 1.236 1.07 1.835 2.809 1.305 3.495.998.108-.776.417-1.305.76-1.605-2.665-.3-5.466-1.332-5.466-5.93 0-1.31.465-2.38 1.235-3.22-.135-.303-.54-1.523.105-3.176 0 0 1.005-.322 3.3 1.23.96-.267 1.98-.399 3-.405 1.02.006 2.04.138 3 .405 2.28-1.552 3.285-1.23 3.285-1.23.645 1.653.24 2.873.12 3.176.765.84 1.23 1.91 1.23 3.22 0 4.61-2.805 5.625-5.475 5.92.42.36.81 1.096.81 2.22 0 1.606-.015 2.896-.015 3.286 0 .315.21.69.825.57C20.565 22.092 24 17.592 24 12.297c0-6.627-5.373-12-12-12"
                />
              </svg>
              <svg v-else-if="l.icon === 'gitee'" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true">
                <path
                  d="M11.984 0A12 12 0 0 0 0 12a12 12 0 0 0 12 12 12 12 0 0 0 12-12A12 12 0 0 0 12 0a12 12 0 0 0-.016 0zm6.131 16.994h-2.404a1.393 1.393 0 0 1-1.39-1.39v-3.892a1.393 1.393 0 0 0-1.39-1.39H5.766a2.734 2.734 0 0 0-1.246.297 2.61 2.61 0 0 1 2.17-1.905h10.009a1.393 1.393 0 0 1 1.39 1.39v1.083a1.393 1.393 0 0 1-1.39 1.39h-2.404a1.393 1.393 0 0 0-1.39 1.39v1.391a1.393 1.393 0 0 0 1.39 1.39h2.404a1.393 1.393 0 0 1 1.39 1.39v.075a1.393 1.393 0 0 1-1.39 1.39z"
                />
              </svg>
              {{ l.label }}
              <span class="ext" aria-hidden="true">↗</span>
            </a>
          </template>
        </div>
      </div>
    </footer>

    <!-- 右下角悬浮：联系我（hover 上滑面板）+ 回到顶部 -->
    <div
      class="contact-widget"
      :class="{ open: contactOpen }"
      @mouseenter="openContactPanel"
      @mouseleave="scheduleCloseContact"
    >
      <!-- 联系我面板：从下往上滑出 -->
      <div class="contact-panel">
        <div class="cp-title">
          <span class="cp-dot" />联系我
          <small>期待与你交流</small>
        </div>

        <div class="cp-rows">
          <div class="cp-row">
            <span class="cp-ico">
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8">
                <rect x="3" y="5" width="18" height="14" rx="2.5" />
                <path d="M4 7l8 6 8-6" />
              </svg>
            </span>
            <div class="cp-body">
              <div class="cp-label">邮箱</div>
              <div class="cp-value">{{ profile.contact.email }}</div>
            </div>
            <button class="cp-copy" @click="copyEmail">复制</button>
          </div>

          <div v-if="profile.contact.phone" class="cp-row">
            <span class="cp-ico">
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8">
                <path d="M6.5 3h3l1.5 4-2 1.5a12 12 0 0 0 5 5l1.5-2 4 1.5v3c0 1.1-.9 2-2 2A17 17 0 0 1 4.5 5c0-1.1.9-2 2-2z" />
              </svg>
            </span>
            <div class="cp-body">
              <div class="cp-label">电话</div>
              <div class="cp-value">{{ profile.contact.phone }}</div>
            </div>
            <button class="cp-copy" @click="copyPhone">复制</button>
          </div>

          <div class="cp-row">
            <span class="cp-ico">
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8">
                <path d="M12 21s7-5.5 7-11a7 7 0 1 0-14 0c0 5.5 7 11 7 11z" />
                <circle cx="12" cy="10" r="2.6" />
              </svg>
            </span>
            <div class="cp-body">
              <div class="cp-label">坐标</div>
              <div class="cp-value">{{ profile.contact.location }}</div>
            </div>
          </div>
        </div>

        <div class="qr-block">
          <div class="qr-title">扫码联系 / 关注我（点击二维码可放大）</div>
          <div class="qr-grid">
            <div
              v-for="q in QR_META"
              :key="q.key"
              class="qr-item"
              :class="{ 'qr-empty-item': !profile.qrCodes[q.key] }"
              @click="openQrPreview(q)"
            >
              <div class="qr-img">
                <img v-if="profile.qrCodes[q.key]" :src="profile.qrCodes[q.key]" :alt="q.label" loading="lazy" />
                <span v-else class="qr-placeholder">待上传</span>
              </div>
              <div class="qr-label">
                <span class="qr-dot" :style="{ background: q.color }" />{{ q.label }}
              </div>
            </div>
          </div>
          <div class="qr-tip">点击二维码可放大单独展示</div>
        </div>
      </div>

      <!-- 悬浮按钮组 -->
      <div class="float-contact">
        <button class="fc-main" title="联系我" @click="toggleContactPanel">
          <img v-if="profile.avatarImage" class="fc-avatar" :src="profile.avatarImage" alt="头像" />
          <span v-else class="fc-avatar fc-avatar-fallback">{{ profile.logoText }}</span>
          <span class="fc-text">联系我</span>
        </button>
        <button class="fc-top" :class="{ hidden: !scrolled }" title="回到顶部" @click="scrollTop">
          <svg viewBox="0 0 24 24" width="16" height="16" aria-hidden="true">
            <path d="M6 14l6-6 6 6" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round" />
          </svg>
        </button>
      </div>
    </div>

    <!-- 二维码放大弹框 -->
    <el-dialog v-model="qrPreviewVisible" :title="qrPreview?.label" width="360px" align-center>
      <div class="qr-preview">
        <img v-if="qrPreview?.src" :src="qrPreview.src" :alt="qrPreview?.label" />
        <p class="qr-preview-hint">{{ qrPreview?.hint }}</p>
      </div>
    </el-dialog>
  </div>
</template>

<style scoped>
.layout {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
}

/* ===== 顶部导航（fixed，透明 → 滚动吸顶白底） ===== */
.navbar {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  z-index: 100;
  border-bottom: 1px solid transparent;
  transition: background 0.25s, box-shadow 0.25s, border-color 0.25s;
}

.navbar.solid {
  background: rgba(255, 255, 255, 0.92);
  backdrop-filter: blur(12px);
  border-bottom: 1px solid var(--border);
  box-shadow: 0 1px 10px rgba(15, 23, 42, 0.05);
}

.navbar-inner {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 28px;
  height: 64px;
  width: 100%;
  padding: 0 22px;
}

.brand {
  display: flex;
  align-items: center;
  gap: 10px;
  cursor: pointer;
  flex-shrink: 0;
}

.brand-logo {
  width: 38px;
  height: 38px;
  border-radius: 10px;
  background: linear-gradient(135deg, var(--primary), #7c3aed);
  color: #fff;
  font-family: Georgia, serif;
  font-size: 20px;
  font-weight: 700;
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 4px 10px rgba(37, 99, 235, 0.35);
}

.brand-logo-img {
  width: 38px;
  height: 38px;
  border-radius: 10px;
  object-fit: cover;
  box-shadow: 0 4px 10px rgba(37, 99, 235, 0.35);
}

.brand-logo-img.small {
  width: 34px;
  height: 34px;
}

.brand-logo.small {
  width: 34px;
  height: 34px;
  font-size: 18px;
}

.brand-text {
  display: flex;
  flex-direction: column;
  line-height: 1.25;
}

.brand-text strong {
  font-size: 15px;
}

.brand-text small {
  color: var(--text-sub);
  font-size: 12px;
}

.nav {
  display: flex;
  gap: 6px;
  justify-content: flex-end;
}

.nav-item {
  padding: 8px 18px;
  border-radius: 20px;
  color: var(--text-main);
  text-decoration: none;
  font-size: 14.5px;
  transition: all 0.2s;
}

.nav-item:hover {
  background: #eff6ff;
  color: var(--primary);
}

.nav-item.active {
  background: var(--primary);
  color: #fff;
}

.main {
  flex: 1;
}

/* 非首页：内容下移，避免被固定导航遮挡 */
.main.offset {
  padding-top: 64px;
}

/* 子页面纸感背景（方案 D）：极淡渐变 + 整页纸面噪点 */
.main.paper {
  position: relative;
  background: linear-gradient(180deg, #fcfdff 0%, #f3f5fa 70%, #f1f4f9 100%);
}

.main.paper::before {
  content: '';
  position: fixed;
  inset: 0;
  z-index: 1;
  pointer-events: none;
  opacity: 0.05;
  background: url("data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' width='140' height='140'%3E%3Cfilter id='n'%3E%3CfeTurbulence type='fractalNoise' baseFrequency='0.85' numOctaves='2'/%3E%3C/filter%3E%3Crect width='140' height='140' filter='url(%23n)'/%3E%3C/svg%3E");
}

/* ===== 右下角悬浮：联系我（hover 上滑面板）+ 回到顶部 ===== */
.contact-widget {
  position: fixed;
  right: 26px;
  bottom: 26px;
  z-index: 200;
  display: flex;
  flex-direction: column;
  align-items: flex-end;
}

/* 联系我面板：默认隐藏在下，hover 后从下往上滑出 */
.contact-panel {
  position: absolute;
  right: 0;
  bottom: calc(100% + 14px);
  width: 348px;
  background: #fff;
  border: 1px solid var(--border);
  border-radius: 16px;
  box-shadow: 0 22px 50px rgba(15, 23, 42, 0.18);
  padding: 18px 18px 16px;
  opacity: 0;
  transform: translateY(18px) scale(0.98);
  pointer-events: none;
  transition:
    opacity 0.28s cubic-bezier(0.22, 1, 0.36, 1),
    transform 0.28s cubic-bezier(0.22, 1, 0.36, 1);
  transform-origin: bottom right;
}

.contact-widget.open .contact-panel {
  opacity: 1;
  transform: translateY(0) scale(1);
  pointer-events: auto;
}

/* 小三角指向胶囊 */
.contact-panel::after {
  content: '';
  position: absolute;
  right: 34px;
  bottom: -7px;
  width: 13px;
  height: 13px;
  background: #fff;
  border-right: 1px solid var(--border);
  border-bottom: 1px solid var(--border);
  transform: rotate(45deg);
}

.cp-title {
  font-size: 15px;
  font-weight: 700;
  margin-bottom: 12px;
  display: flex;
  align-items: center;
  gap: 8px;
}

.cp-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: #22c55e;
  box-shadow: 0 0 0 3px rgba(34, 197, 94, 0.16);
}

.cp-title small {
  font-weight: 400;
  color: #94a3b8;
  font-size: 11.5px;
  margin-left: auto;
}

.cp-rows {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.cp-row {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 9px 8px;
  border-radius: 9px;
  transition: background 0.2s;
}

.cp-row:hover {
  background: #f8fafc;
}

.cp-ico {
  width: 30px;
  height: 30px;
  border-radius: 9px;
  background: #eff6ff;
  color: var(--primary);
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.cp-ico svg {
  width: 15px;
  height: 15px;
}

.cp-body {
  flex: 1;
  min-width: 0;
}

.cp-label {
  font-size: 11px;
  color: #94a3b8;
  line-height: 1.2;
}

.cp-value {
  font-size: 13px;
  color: #334155;
  line-height: 1.5;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  font-weight: 500;
}

.cp-copy {
  border: none;
  background: transparent;
  color: #94a3b8;
  font-size: 11.5px;
  cursor: pointer;
  padding: 4px 7px;
  border-radius: 6px;
  font-family: inherit;
  transition: all 0.18s;
  flex-shrink: 0;
}

.cp-copy:hover {
  background: #eff6ff;
  color: var(--primary);
}

/* 二维码区 */
.qr-block {
  margin-top: 12px;
  padding-top: 14px;
  border-top: 1px dashed var(--border);
}

.qr-title {
  font-size: 11.5px;
  color: #94a3b8;
  margin-bottom: 10px;
}

.qr-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 12px;
}

.qr-item {
  text-align: center;
  cursor: pointer;
  transition: transform 0.2s;
}

.qr-item:hover {
  transform: translateY(-2px);
}

.qr-empty-item {
  cursor: default;
}

.qr-empty-item:hover {
  transform: none;
}

.qr-img {
  width: 84px;
  height: 84px;
  margin: 0 auto 7px;
  border-radius: 10px;
  border: 1px solid var(--border);
  overflow: hidden;
  background: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
}

.qr-img img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.qr-placeholder {
  font-size: 11px;
  color: #cbd5e1;
}

.qr-label {
  font-size: 12px;
  color: #64748b;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 4px;
}

.qr-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
}

.qr-tip {
  text-align: center;
  font-size: 10.5px;
  color: #cbd5e1;
  margin-top: 8px;
}

/* 二维码大图弹框 */
.qr-preview {
  text-align: center;
}

.qr-preview img {
  width: 240px;
  height: 240px;
  object-fit: contain;
  border: 1px solid var(--border);
  border-radius: 12px;
  display: block;
  margin: 0 auto;
}

.qr-preview-hint {
  margin: 14px 0 0;
  font-size: 12.5px;
  color: var(--text-sub);
}

/* 悬浮按钮组 */
.float-contact {
  display: flex;
  align-items: stretch;
  gap: 2px;
  filter: drop-shadow(0 10px 24px rgba(15, 23, 42, 0.14));
}

.fc-main {
  display: flex;
  align-items: center;
  gap: 10px;
  background: #fff;
  color: #334155;
  border: 1px solid var(--border);
  border-radius: 34px;
  padding: 7px 22px 7px 7px;
  cursor: pointer;
  font-size: 14.5px;
  font-family: inherit;
  transition: transform 0.25s, border-color 0.25s, box-shadow 0.25s;
}

.fc-main:hover,
.contact-widget.open .fc-main {
  transform: translateY(-3px);
  border-color: var(--primary);
  color: var(--primary);
  box-shadow: 0 10px 24px rgba(37, 99, 235, 0.16);
}

.fc-avatar {
  width: 38px;
  height: 38px;
  border-radius: 50%;
  object-fit: cover;
  flex-shrink: 0;
}

.fc-avatar-fallback {
  background: linear-gradient(135deg, var(--primary), #7c3aed);
  color: #fff;
  font-family: Georgia, serif;
  font-size: 17px;
  font-weight: 700;
  display: flex;
  align-items: center;
  justify-content: center;
}

.fc-text {
  white-space: nowrap;
}

.fc-top {
  width: 46px;
  padding: 0;
  background: #fff;
  color: #334155;
  border: 1px solid var(--border);
  border-radius: 18px;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: hidden;
  transition: width 0.3s, opacity 0.3s, border-width 0.3s, border-color 0.25s, color 0.25s;
}

.fc-top:hover {
  border-color: var(--primary);
  color: var(--primary);
}

/* 页面未滚动时收起回顶部按钮 */
.fc-top.hidden {
  width: 0;
  min-width: 0;
  opacity: 0;
  border-width: 0;
  pointer-events: none;
}

/* ===== 页脚（浅色 · 冷白蓝，内容贴左与顶部导航对齐） ===== */
.footer {
  background: #f4f7fc;
  border-top: 1px solid var(--border);
  color: #64748b;
  padding: 26px 0;
}

.footer-inner {
  display: flex;
  align-items: center;
  justify-content: flex-start;
  gap: 20px 0;
  flex-wrap: wrap;
  padding-right: 45px;
}

.footer-brand {
  display: flex;
  gap: 14px;
  align-items: center;
  /* 页脚内容左边距（最终确认值） */
  padding-left: 45px;
}

.footer-brand strong {
  color: #1f2937;
  font-size: 15px;
}

/* 页脚品牌名：Cinzel 艺术字体（罗马大写衬线 + 宽字距，典雅大气） */
.footer-brand .footer-brand-name {
  font-family: 'Cinzel', Georgia, 'Times New Roman', serif;
  font-weight: 600;
  font-size: 16.5px;
  letter-spacing: 0.09em;
  text-transform: uppercase;
  color: #1f2937;
  line-height: 1.3;
}

.footer-brand p {
  margin: 4px 0 0;
  font-size: 12.5px;
  color: #64748b;
}

.footer-links {
  display: flex;
  align-items: center;
}

.footer-links :deep(.el-link) {
  color: #64748b;
  font-size: 12.5px;
}

.footer-links :deep(.el-link:hover) {
  color: var(--primary);
}

.beian-police {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  color: #64748b;
  font-size: 12.5px;
  text-decoration: none;
  transition: color 0.2s;
}

.beian-police:hover {
  color: var(--primary);
}

.police-badge {
  width: 15px;
  height: 15px;
  object-fit: contain;
  opacity: 0.85;
  transition: opacity 0.2s;
}

.beian-police:hover .police-badge {
  opacity: 1;
}

/* ===== 页脚单行链接条（友情链接 / 源码 / 工具与云）=====
   整体包在一个 div 内，距左侧品牌块 45px，从左向右依次平铺 */
.footer-linkbar {
  display: flex;
  align-items: center;
  justify-content: flex-start;
  flex-wrap: wrap;
  gap: 6px 10px;
  font-size: 12.5px;
  margin-left: 55px;
}

.linkbar-label {
  color: #94a3b8;
}

.linkbar-sep {
  color: #cbd5e1;
}

.footer-link {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  color: #64748b;
  text-decoration: none;
  font-size: 12.5px;
  transition: color 0.2s;
}

.footer-link:hover {
  color: var(--primary);
}

.footer-link svg {
  width: 13px;
  height: 13px;
  flex-shrink: 0;
}

.footer-link .ext {
  font-size: 10px;
  opacity: 0.5;
  margin-left: 1px;
}

@media (max-width: 768px) {
  .footer-inner {
    padding-right: 22px;
  }
  .footer-linkbar {
    margin-left: 0;
    padding-left: 55px;
  }
  .footer-brand-name {
    font-size: 14px;
    letter-spacing: 0.06em;
  }
}

@media (max-width: 768px) {
  .nav {
    gap: 0;
  }
  .nav-item {
    padding: 8px 12px;
    font-size: 13.5px;
  }
  .contact-widget {
    right: 16px;
    bottom: 16px;
  }
  .contact-panel {
    width: min(340px, calc(100vw - 32px));
  }
  .fc-main {
    padding: 6px 16px 6px 6px;
    font-size: 13.5px;
  }
  .fc-avatar {
    width: 32px;
    height: 32px;
  }
  .fc-top {
    width: 38px;
  }
}
</style>
