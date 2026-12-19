<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import TypeWriter from '@/components/TypeWriter.vue'
import DotGrid from '@/components/DotGrid.vue'
import CertThumb from '@/components/CertThumb.vue'
import { useReveal } from '@/composables/useReveal'
import { profile, skillGroups, skillIcons, projects, educationList, workList, honors } from '@/stores/portfolio'
import { techIconUrl, type Project } from '@/data/portfolio'

const featured = computed(() =>
  projects.value
    .slice()
    .sort((a, b) => (a.sortOrder ?? 99) - (b.sortOrder ?? 99))
    .filter((p) => p.featured !== false)
    .slice(0, 3),
)

/** 图标流拆成两行，偶数序第一行正向、奇数序第二行反向 */
const marqueeRow1 = computed(() => skillIcons.value.filter((_, i) => i % 2 === 0))
const marqueeRow2 = computed(() => skillIcons.value.filter((_, i) => i % 2 === 1))

/** 首页精选：优先 2 条荣誉 + 2 张证书，数量不足时用同类补齐 */
const honorHighlights = computed(() => {
  const honorList = honors.value.filter((h) => h.level !== '证书')
  const certList = honors.value.filter((h) => h.level === '证书')
  return [...honorList.slice(0, 2), ...certList.slice(0, 2), ...honorList.slice(2), ...certList.slice(2)].slice(0, 4)
})

const honorCount = computed(() => honors.value.filter((h) => h.level !== '证书').length)
const certCount = computed(() => honors.value.filter((h) => h.level === '证书').length)
const honorType = (level: string): 'honor' | 'cert' => (level === '证书' ? 'cert' : 'honor')

const coverStyles = [
  'linear-gradient(135deg, #0ea5e9, #6366f1)',
  'linear-gradient(135deg, #059669, #2563eb)',
  'linear-gradient(135deg, #8b5cf6, #ec4899)',
]
function coverStyle(p: Project, idx: number): string {
  return coverStyles[idx % coverStyles.length]
}

/* ===== 滚动进入动效（方案 A：轻盈淡入上移） ===== */
const { scan } = useReveal()
// 首页数据异步加载完成后，重新扫描新渲染的元素
watch([skillGroups, skillIcons, projects, educationList, workList, honors], () => scan())

/* ===== Hero 光斑轻微视差 ===== */
const heroGlowEl = ref<HTMLElement>()
let parallaxRaf = 0
function onParallaxScroll() {
  if (parallaxRaf) return
  parallaxRaf = requestAnimationFrame(() => {
    parallaxRaf = 0
    const el = heroGlowEl.value
    if (!el) return
    const y = window.scrollY
    const heroH = el.parentElement?.offsetHeight ?? 900
    if (y > heroH) return
    el.style.transform = `translate3d(0, ${(y * 0.16).toFixed(1)}px, 0)`
  })
}
onMounted(() => window.addEventListener('scroll', onParallaxScroll, { passive: true }))
onBeforeUnmount(() => {
  window.removeEventListener('scroll', onParallaxScroll)
  cancelAnimationFrame(parallaxRaf)
})
</script>

<template>
  <div>
    <!-- Hero：交互式点阵背景（浅色雾光主题） -->
    <DotGrid class="hero">
      <div ref="heroGlowEl" class="hero-glow" />
      <div class="page-container hero-inner">
        <img v-if="profile.avatarImage" class="hero-avatar" :src="profile.avatarImage" alt="个人头像" />
        <div v-else class="hero-avatar hero-avatar-fallback">{{ profile.logoText }}</div>
        <h1 class="hero-name">{{ profile.name }}</h1>
        <p class="hero-motto">{{ profile.motto }}</p>
        <div class="hero-typing"><TypeWriter :phrases="profile.typing" /></div>
        <p class="hero-intro">{{ profile.intro }}</p>
        <div class="hero-actions">
          <router-link to="/project"><el-button type="primary" round size="large">查看我的项目</el-button></router-link>
          <router-link to="/blog"><el-button round size="large" class="ghost-btn">技术博客</el-button></router-link>
        </div>
      </div>
      <div class="hero-wave">
        <svg viewBox="0 0 1440 90" preserveAspectRatio="none">
          <path d="M0,50 C240,90 480,10 720,40 C960,70 1200,20 1440,55 L1440,90 L0,90 Z" fill="#f7f8fa" />
        </svg>
      </div>
    </DotGrid>

    <!-- 技能：图标滚动流 + 分类卡片 -->
    <section class="section">
      <div class="page-container">
        <h2 class="section-title" data-anim>技术栈</h2>
        <p class="section-subtitle" data-anim style="--i: 1">扎实后端 · 兼具前端 · AI 智能体实践</p>

        <div class="marquee-wrap">
          <div v-for="(row, ri) in [marqueeRow1, marqueeRow2]" :key="ri" class="marquee" :class="{ reverse: ri === 1 }">
            <div class="marquee-track">
              <span v-for="(s, si) in [...row, ...row]" :key="si" class="tech-chip" :title="s.name">
                <img :src="techIconUrl(s.icon)" :alt="s.name" loading="lazy" />
              </span>
            </div>
          </div>
        </div>

        <div class="skill-groups">
          <div
            v-for="(g, gi) in skillGroups"
            :key="g.name"
            class="skill-group card card-hover"
            data-anim
            :style="{ '--i': gi }"
          >
            <div class="skill-group-head">
              <span class="sg-icon">{{ g.name.split('&')[0].trim().slice(0, 2) }}</span>
              <strong>{{ g.name }}</strong>
            </div>
            <div class="skill-chips">
              <span v-for="s in g.items" :key="s" class="skill-chip">{{ s }}</span>
            </div>
          </div>
        </div>
      </div>
    </section>

    <!-- 过往项目 -->
    <section class="section section-alt">
      <div class="page-container">
        <h2 class="section-title" data-anim>过往项目</h2>
        <p class="section-subtitle" data-anim style="--i: 1">从企业级微服务到 AI 智能体的工程实践</p>
        <el-row :gutter="20">
          <el-col v-for="(p, idx) in featured" :key="p.id" :xs="24" :md="8">
            <router-link
              :to="`/project/${p.id}`"
              class="proj-card card card-hover"
              :data-anim="idx === 0 ? 'left' : idx === featured.length - 1 ? 'right' : undefined"
              :style="{ '--i': idx }"
            >
              <div class="proj-cover">
                <img v-if="p.cover" :src="p.cover" :alt="p.name" loading="lazy" />
                <div v-else class="cover-fallback" :style="{ background: coverStyle(p, idx) }">
                  <span class="cover-name">{{ p.name }}</span>
                </div>
                <span class="cover-cat">{{ p.category }}</span>
              </div>
              <div class="proj-body">
                <div class="proj-period">{{ p.period }}</div>
                <h3>{{ p.name }}</h3>
                <p class="proj-summary">{{ p.summary }}</p>
                <div class="proj-tags">
                  <el-tag v-for="t in p.techStack.slice(0, 3)" :key="t" size="small" effect="plain" round>{{ t }}</el-tag>
                  <el-tag v-if="p.techStack.length > 3" size="small" type="info" effect="plain" round>+{{ p.techStack.length - 3 }}</el-tag>
                </div>
              </div>
            </router-link>
          </el-col>
        </el-row>
        <div class="center-more">
          <router-link to="/project"><el-button round>查看全部 {{ projects.length }} 个项目 →</el-button></router-link>
        </div>
      </div>
    </section>

    <!-- 教育经历 + 工作经历 -->
    <section class="section">
      <div class="page-container">
        <h2 class="section-title" data-anim>教育 & 工作经历</h2>
        <p class="section-subtitle" data-anim style="--i: 1">脚踏实地，一步一个脚印</p>
        <el-row :gutter="24">
          <el-col :xs="24" :md="11">
            <h3 class="col-title" data-anim="left">🎓 教育经历</h3>
            <div
              v-for="(e, ei) in educationList"
              :key="e.school"
              class="edu-card card card-hover"
              data-anim="left"
              :style="{ '--i': ei + 1 }"
            >
              <div class="edu-school">{{ e.school }}</div>
              <el-tag type="primary" effect="dark" size="small" round>{{ e.degree }}</el-tag>
              <span class="edu-period">{{ e.period }}</span>
              <div class="edu-major">{{ e.major }} 专业</div>
              <p v-if="e.note" class="edu-note">{{ e.note }}</p>
            </div>
          </el-col>
          <el-col :xs="24" :md="13">
            <h3 class="col-title" data-anim="right">💼 工作经历</h3>
            <el-timeline>
              <el-timeline-item
                v-for="(w, i) in workList"
                :key="w.company"
                :timestamp="w.period"
                :type="i === 0 ? 'primary' : undefined"
                :hollow="i !== 0"
                placement="top"
                data-anim="right"
                :style="{ '--i': i + 1 }"
              >
                <div class="work-card card card-hover">
                  <strong>{{ w.company }}</strong>
                  <el-tag size="small" type="warning" effect="plain" round>{{ w.role }}</el-tag>
                  <p class="work-desc">{{ w.description }}</p>
                </div>
              </el-timeline-item>
            </el-timeline>
          </el-col>
        </el-row>
      </div>
    </section>

    <!-- 荣誉与证书 -->
    <section class="section section-alt home-honors">
      <div class="page-container">
        <h2 class="section-title" data-anim>荣誉与证书</h2>
        <p class="section-subtitle" data-anim style="--i: 1">被认可的努力 · 专业能力的注脚</p>

        <div class="home-honor-summary" data-anim style="--i: 2">
          <span><b>{{ honorCount }}</b> 项荣誉</span>
          <i />
          <span><b>{{ certCount }}</b> 份证书</span>
        </div>

        <el-row :gutter="20">
          <el-col v-for="(h, hi) in honorHighlights" :key="h.title" :xs="24" :sm="12" :md="6">
            <router-link to="/honor" class="home-honor-link" data-anim :style="{ '--i': hi }">
              <span class="home-honor-thumb"><CertThumb :type="honorType(h.level)" /></span>
              <span class="home-honor-body">
                <span class="home-honor-type" :class="honorType(h.level)">{{ h.level }}</span>
                <strong class="home-honor-title">{{ h.title }}</strong>
                <span class="home-honor-date">{{ h.date }}</span>
              </span>
            </router-link>
          </el-col>
        </el-row>

        <div class="center-more">
          <router-link to="/honor"><el-button round>查看全部荣誉与证书 →</el-button></router-link>
        </div>
      </div>
    </section>
  </div>
</template>

<style scoped>
/* ===== 滚动进入动效（方案 A：轻盈淡入上移） =====
   元素初始隐藏，进入视口后由 useReveal 添加 .in-view 触发；
   --i 为同组元素交错序号，data-anim="left|right" 为左右方向进入 */
[data-anim] {
  opacity: 0;
  transform: translateY(28px);
  transition:
    opacity 0.7s cubic-bezier(0.22, 1, 0.36, 1),
    transform 0.7s cubic-bezier(0.22, 1, 0.36, 1);
  transition-delay: calc(var(--i, 0) * 90ms);
  will-change: opacity, transform;
}

[data-anim='left'] {
  transform: translateX(-44px);
}

[data-anim='right'] {
  transform: translateX(44px);
}

[data-anim].in-view {
  opacity: 1;
  transform: none;
}

/* 模块标题下划线扫入 */
.section-title {
  position: relative;
  padding-bottom: 14px;
}

.section-title::after {
  content: '';
  position: absolute;
  left: 50%;
  bottom: 0;
  transform: translateX(-50%);
  width: 0;
  height: 3px;
  border-radius: 3px;
  background: linear-gradient(90deg, var(--primary), #7c3aed);
  transition: width 0.9s cubic-bezier(0.22, 1, 0.36, 1) 0.25s;
}

.section-title.in-view::after {
  width: 64px;
}

@media (prefers-reduced-motion: reduce) {
  [data-anim] {
    opacity: 1;
    transform: none;
    transition: none;
  }
  .section-title::after {
    width: 64px;
    transition: none;
  }
}

/* ===== Hero（浅色雾光主题，点阵动效由 DotGrid 组件渲染） ===== */
.hero {
  color: #0f172a;
  text-align: center;
  /* 顶部导航悬浮在动效区上（64px），内容留出呼吸空间 */
  padding: 124px 0 110px;
  background: linear-gradient(170deg, #fdfeff 0%, #f2f5fa 45%, #e8edf6 100%);
}

.hero-glow {
  position: absolute;
  inset: 0;
  pointer-events: none;
  background:
    radial-gradient(820px 460px at 18% 8%, rgba(37, 99, 235, 0.1), transparent 65%),
    radial-gradient(760px 480px at 84% 16%, rgba(124, 58, 237, 0.09), transparent 65%),
    radial-gradient(900px 520px at 50% 108%, rgba(14, 165, 233, 0.08), transparent 65%);
}

.hero-inner {
  position: relative;
  z-index: 1;
  max-width: 780px;
}

.hero-avatar {
  width: 96px;
  height: 96px;
  border-radius: 50%;
  object-fit: cover;
  margin: 0 auto 18px;
  display: block;
  box-shadow:
    0 0 0 3px #fff,
    0 0 0 5px rgba(37, 99, 235, 0.28),
    0 16px 34px rgba(15, 23, 42, 0.2);
}

.hero-avatar-fallback {
  background: linear-gradient(135deg, var(--primary), #7c3aed);
  color: #fff;
  font-family: Georgia, serif;
  font-size: 42px;
  line-height: 96px;
  text-align: center;
  box-shadow: 0 10px 30px rgba(37, 99, 235, 0.35);
}

.hero-name {
  font-size: 44px;
  margin: 0 0 8px;
  letter-spacing: 2px;
  color: #0f172a;
}

.hero-motto {
  color: #64748b;
  margin: 0 0 14px;
  letter-spacing: 4px;
}

.hero-typing {
  font-size: 22px;
  min-height: 34px;
  color: var(--primary);
}

.hero-intro {
  color: #475569;
  font-size: 14.5px;
  line-height: 1.9;
  margin: 18px auto 26px;
  max-width: 680px;
  text-align: justify;
}

.hero-actions {
  display: flex;
  gap: 14px;
  justify-content: center;
}

.ghost-btn {
  color: #334155;
  border-color: #cbd5e1;
  background: rgba(255, 255, 255, 0.8);
}

.ghost-btn:hover {
  color: var(--primary);
  border-color: var(--primary);
}

.hero-wave {
  position: absolute;
  bottom: -1px;
  left: 0;
  right: 0;
  z-index: 2;
}

.hero-wave svg {
  display: block;
  width: 100%;
  height: 90px;
}

/* ===== 技术栈：图标滚动流 ===== */
.marquee-wrap {
  display: flex;
  flex-direction: column;
  gap: 14px;
  margin-bottom: 44px;
}

.marquee {
  overflow: hidden;
  -webkit-mask-image: linear-gradient(90deg, transparent, #000 8%, #000 92%, transparent);
  mask-image: linear-gradient(90deg, transparent, #000 8%, #000 92%, transparent);
}

.marquee-track {
  display: flex;
  gap: 14px;
  width: max-content;
  animation: marquee-scroll 42s linear infinite;
}

.marquee.reverse .marquee-track {
  animation: marquee-scroll-rev 50s linear infinite;
}

.marquee:hover .marquee-track {
  animation-play-state: paused;
}

@keyframes marquee-scroll {
  to {
    transform: translateX(-50%);
  }
}

@keyframes marquee-scroll-rev {
  from {
    transform: translateX(-50%);
  }
  to {
    transform: translateX(0);
  }
}

@media (prefers-reduced-motion: reduce) {
  .marquee-track {
    animation: none;
  }
}

.tech-chip {
  width: 58px;
  height: 58px;
  border-radius: 14px;
  background: #fff;
  border: 1px solid var(--border);
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  box-shadow: 0 2px 8px rgba(15, 23, 42, 0.05);
  transition: transform 0.25s, box-shadow 0.25s, border-color 0.25s;
}

.tech-chip:hover {
  transform: translateY(-5px) scale(1.1);
  box-shadow: 0 10px 22px rgba(37, 99, 235, 0.18);
  border-color: var(--primary);
}

.tech-chip img {
  width: 36px;
  height: 36px;
  object-fit: contain;
}

/* ===== 技能分类卡片（保留） ===== */
.skill-groups {
  display: grid;
  grid-template-columns: repeat(5, 1fr);
  gap: 16px;
}

.skill-group {
  padding: 18px 16px;
}

.skill-group-head {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 14px;
}

.sg-icon {
  width: 34px;
  height: 34px;
  border-radius: 9px;
  background: #eff6ff;
  color: var(--primary);
  font-size: 12px;
  font-weight: 700;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.skill-chips {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.skill-chip {
  font-size: 12px;
  padding: 4px 10px;
  border-radius: 6px;
  background: var(--bg-page);
  border: 1px solid var(--border);
  color: #475569;
  transition: all 0.15s;
  cursor: default;
}

.skill-chip:hover {
  background: #eff6ff;
  border-color: var(--primary-light);
  color: var(--primary);
}

/* ===== 项目卡片（封面图 + 回退渐变） ===== */
.section-alt {
  background: #fff;
}

.proj-card {
  display: block;
  text-decoration: none;
  color: inherit;
  overflow: hidden;
  height: 100%;
  margin-bottom: 20px;
}

.proj-cover {
  position: relative;
  height: 150px;
  overflow: hidden;
}

.proj-cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.35s;
}

.proj-card:hover .proj-cover img {
  transform: scale(1.05);
}

.cover-fallback {
  position: absolute;
  inset: 0;
  display: flex;
  align-items: center;
  justify-content: center;
}

.cover-fallback::after {
  content: '';
  position: absolute;
  inset: 0;
  background-image: radial-gradient(rgba(255, 255, 255, 0.25) 1px, transparent 1px);
  background-size: 22px 22px;
  opacity: 0.5;
}

.cover-name {
  position: relative;
  z-index: 1;
  color: #fff;
  font-size: 20px;
  font-weight: 700;
  letter-spacing: 1px;
  text-shadow: 0 2px 12px rgba(0, 0, 0, 0.3);
}

.cover-cat {
  position: absolute;
  top: 12px;
  left: 12px;
  z-index: 2;
  background: rgba(0, 0, 0, 0.32);
  backdrop-filter: blur(4px);
  color: #fff;
  font-size: 11.5px;
  padding: 4px 10px;
  border-radius: 20px;
  border: 1px solid rgba(255, 255, 255, 0.25);
}

.proj-body {
  padding: 16px 18px 18px;
}

.proj-period {
  font-size: 12px;
  color: var(--text-sub);
  margin-bottom: 6px;
}

.proj-body h3 {
  margin: 0 0 8px;
  font-size: 16.5px;
}

.proj-summary {
  font-size: 13px;
  color: var(--text-sub);
  line-height: 1.7;
  margin: 0 0 12px;
  display: -webkit-box;
  -webkit-line-clamp: 3;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.proj-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.center-more {
  text-align: center;
  margin-top: 10px;
}

/* ===== 教育 & 工作 ===== */
.col-title {
  font-size: 17px;
  margin: 0 0 18px;
}

.edu-card {
  padding: 22px;
}

.edu-school {
  font-size: 18px;
  font-weight: 700;
  display: inline-block;
  margin-right: 10px;
}

.edu-period {
  color: var(--text-sub);
  margin-left: 10px;
  font-size: 13px;
}

.edu-major {
  margin: 10px 0;
  color: var(--primary);
  font-weight: 600;
}

.edu-note {
  color: var(--text-sub);
  font-size: 13px;
  line-height: 1.8;
  margin: 0;
}

.work-card {
  padding: 14px 18px;
}

.work-card strong {
  font-size: 15px;
  margin-right: 10px;
}

.work-desc {
  color: var(--text-sub);
  font-size: 13px;
  line-height: 1.7;
  margin: 8px 0 0;
}

/* ===== 荣誉与证书 ===== */
.home-honor-summary {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 14px;
  margin: -20px 0 30px;
  color: var(--text-sub);
  font-size: 12.5px;
}

.home-honor-summary b {
  margin-right: 4px;
  font-family: Georgia, 'Times New Roman', serif;
  font-size: 18px;
  color: #334155;
}

.home-honor-summary i {
  width: 1px;
  height: 16px;
  background: #dbe3ee;
}

.home-honor-link {
  display: flex;
  align-items: center;
  gap: 13px;
  height: 100%;
  padding: 15px 16px;
  margin-bottom: 20px;
  background: #fff;
  border: 1px solid var(--border);
  border-radius: 14px;
  color: inherit;
  text-decoration: none;
  transition: transform 0.28s ease, box-shadow 0.28s ease, border-color 0.28s ease;
}

.home-honor-link:hover {
  transform: translateY(-4px);
  border-color: #dbe3fb;
  box-shadow: 0 14px 30px rgba(15, 23, 42, 0.09);
}

.home-honor-thumb {
  display: flex;
  flex: 0 0 86px;
  width: 86px;
  height: 62px;
}

.home-honor-link:hover .home-honor-thumb :deep(.cert-thumb) {
  transform: rotate(0deg) scale(1.04);
  box-shadow: 0 8px 18px rgba(15, 23, 42, 0.12);
}

.home-honor-body {
  display: flex;
  flex-direction: column;
  min-width: 0;
  gap: 4px;
}

.home-honor-type {
  align-self: flex-start;
  padding: 2px 8px;
  border-radius: 9px;
  font-size: 10.5px;
  font-weight: 600;
  line-height: 1.5;
}

.home-honor-type.honor {
  background: #fff7ed;
  color: #b45309;
}

.home-honor-type.cert {
  background: #eff6ff;
  color: #2563eb;
}

.home-honor-title {
  font-size: 14px;
  line-height: 1.5;
  color: var(--text-main);
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.home-honor-date {
  color: var(--text-sub);
  font-size: 12px;
}

@media (max-width: 768px) {
  .home-honor-summary {
    margin-top: -16px;
  }
}

/* ===== 响应式 ===== */
@media (max-width: 992px) {
  .skill-groups {
    grid-template-columns: repeat(2, 1fr);
  }
}

@media (max-width: 768px) {
  .hero-name {
    font-size: 32px;
  }
  .skill-groups {
    grid-template-columns: 1fr;
  }
  .section {
    padding: 40px 0;
  }
}
</style>
