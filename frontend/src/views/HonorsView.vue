<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import CertThumb from '@/components/CertThumb.vue'
import { honorDisplay, honors, loadHonorDisplay } from '@/stores/portfolio'
import type { Honor } from '@/data/portfolio'

type FilterKey = 'all' | '荣誉' | '证书'

interface DecoratedHonor extends Honor {
  index: number
  key: string
  type: 'honor' | 'cert'
  levelText: '荣誉' | '证书'
  year: string
  sub: string
}

const rootRef = ref<HTMLElement>()
const timelineRef = ref<HTMLElement>()
const ringStageRef = ref<HTMLElement>()
const ringItemsRef = ref<HTMLElement>()

const filter = ref<FilterKey>('all')
const active = ref<DecoratedHonor | null>(null)
const revealed = ref<Set<string>>(new Set())
const progress = ref(0)
const displayedHonor = ref(0)
const displayedCert = ref(0)

const levelOf = (h: Honor): '荣誉' | '证书' => (h.level === '证书' ? '证书' : '荣誉')

function splitDate(label: string): { year: string; sub: string } {
  const text = label || ''
  const match = text.match(/((?:19|20)\d{2})/)
  if (!match) return { year: text || '—', sub: '' }
  return {
    year: match[1],
    sub: text.replace(match[1], '').replace(/^[.\-/年\s]+/, '').trim(),
  }
}

const decorated = computed<DecoratedHonor[]>(() =>
  honors.value.map((h, index) => {
    const levelText = levelOf(h)
    const { year, sub } = splitDate(h.date)
    return {
      ...h,
      index,
      key: `${h.title}-${index}`,
      type: levelText === '证书' ? 'cert' : 'honor',
      levelText,
      year,
      sub,
    }
  }),
)

const honorCount = computed(() => decorated.value.filter((h) => h.levelText === '荣誉').length)
const certCount = computed(() => decorated.value.filter((h) => h.levelText === '证书').length)

const filterOptions = computed(() => [
  { key: 'all' as FilterKey, label: '全部', count: decorated.value.length },
  { key: '荣誉' as FilterKey, label: '荣誉', count: honorCount.value },
  { key: '证书' as FilterKey, label: '证书', count: certCount.value },
])

const filtered = computed(() =>
  filter.value === 'all' ? decorated.value : decorated.value.filter((h) => h.levelText === filter.value),
)

const yearRange = computed(() => {
  const years = decorated.value.map((h) => Number(h.year)).filter((n) => Number.isFinite(n) && n > 1900)
  if (!years.length) return '—'
  const min = Math.min(...years)
  const max = Math.max(...years)
  return min === max ? String(min) : `${min} — ${max}`
})

const displayType = computed(() => honorDisplay.value.displayType)
const ringPeriod = computed(() => honorDisplay.value.ringPeriod || 60)
const pad = (n: number) => String(n).padStart(2, '0')

/* ===== 数字滚动 ===== */
const countRaf: Record<string, number> = {}
function animateNumber(key: string, target: number, setter: (v: number) => void) {
  cancelAnimationFrame(countRaf[key])
  const from = key === 'honor' ? displayedHonor.value : displayedCert.value
  const start = performance.now()
  const step = (now: number) => {
    const p = Math.min(1, (now - start) / 700)
    setter(Math.round(from + (target - from) * (1 - Math.pow(1 - p, 3))))
    if (p < 1) countRaf[key] = requestAnimationFrame(step)
  }
  countRaf[key] = requestAnimationFrame(step)
}
watch(honorCount, (v) => animateNumber('honor', v, (n) => (displayedHonor.value = n)), { immediate: true })
watch(certCount, (v) => animateNumber('cert', v, (n) => (displayedCert.value = n)), { immediate: true })

/* ===== 滚动进入 / 时间轴进度 ===== */
let revealObserver: IntersectionObserver | null = null
let scrollTicking = false

function setupReveal() {
  revealObserver?.disconnect()
  const els = Array.from(rootRef.value?.querySelectorAll<HTMLElement>('.hw-tl-item, .hw-g-card') ?? [])
  if (!els.length) return

  if (typeof IntersectionObserver === 'undefined') {
    const next = new Set(revealed.value)
    els.forEach((el) => el.dataset.key && next.add(el.dataset.key))
    revealed.value = next
    return
  }

  revealObserver = new IntersectionObserver(
    (entries) => {
      let next: Set<string> | null = null
      entries.forEach((entry) => {
        if (!entry.isIntersecting) return
        const key = (entry.target as HTMLElement).dataset.key
        if (key) {
          if (!next) next = new Set(revealed.value)
          next.add(key)
        }
        revealObserver?.unobserve(entry.target)
      })
      if (next) revealed.value = next
    },
    { threshold: 0.15, rootMargin: '0px 0px -6% 0px' },
  )
  els.forEach((el) => {
    const key = el.dataset.key || ''
    if (!revealed.value.has(key)) revealObserver!.observe(el)
  })
}

function updateProgress() {
  if (displayType.value !== 'timeline' || !timelineRef.value) {
    progress.value = 0
    return
  }
  const rect = timelineRef.value.getBoundingClientRect()
  if (!rect.height) return
  const p = (window.innerHeight * 0.55 - rect.top) / rect.height
  progress.value = Math.max(0, Math.min(1, p)) * 100
}

function onScroll() {
  if (scrollTicking) return
  scrollTicking = true
  requestAnimationFrame(() => {
    updateProgress()
    scrollTicking = false
  })
}

/* ===== 环形 ===== */
let ringRaf = 0
let ringCards: HTMLElement[] = []
let baseAngle = 0
let lastRingTs = 0
const ringPaused = ref(false)
const ringW = ref(860)
const ringH = ref(240)
const reduceMotion = typeof matchMedia !== 'undefined' && matchMedia('(prefers-reduced-motion: reduce)').matches

function ringRadius() {
  const w = ringStageRef.value?.clientWidth || 1000
  return w < 560 ? Math.min(250, w * 0.72) : Math.min(465, w * 0.43)
}

function setupRing() {
  ringCards = Array.from(ringItemsRef.value?.querySelectorAll<HTMLElement>('.hw-ring-card') ?? [])
  layoutRing()
}

function layoutRing() {
  if (displayType.value !== 'ring' || !ringCards.length) return
  const radius = ringRadius()
  const step = (Math.PI * 2) / ringCards.length
  const orbitW = radius * 2
  const orbitH = radius * 0.56
  if (ringW.value !== orbitW) ringW.value = orbitW
  if (ringH.value !== orbitH) ringH.value = orbitH

  ringCards.forEach((card, i) => {
    const angle = baseAngle + i * step
    const x = Math.sin(angle) * radius
    const y = Math.cos(angle) * radius * 0.28
    const depth = (Math.cos(angle) + 1) / 2
    const scale = 0.6 + depth * 0.44
    card.style.transform = `translate(-50%,-50%) translate3d(${x}px, ${y}px, 0) scale(${scale})`
    card.style.opacity = String(0.25 + depth * 0.75)
    card.style.zIndex = String(10 + Math.round(depth * 100))
    card.style.pointerEvents = depth > 0.5 ? 'auto' : 'none'
    card.classList.toggle('is-front', depth > 0.9)
  })
}

function ringLoop(ts: number) {
  if (!lastRingTs) lastRingTs = ts
  const dt = Math.min(100, ts - lastRingTs)
  lastRingTs = ts
  if (displayType.value === 'ring') {
    if (!ringPaused.value && !active.value && !reduceMotion) {
      baseAngle += ((Math.PI * 2) / ringPeriod.value) * (dt / 1000)
    }
    layoutRing()
  }
  ringRaf = requestAnimationFrame(ringLoop)
}

function onResize() {
  layoutRing()
  updateProgress()
}

/* ===== 灯箱 ===== */
function open(h: DecoratedHonor) {
  active.value = h
}
function close() {
  active.value = null
}
function onKey(e: KeyboardEvent) {
  if (e.key === 'Escape') close()
}

watch(active, (v) => {
  document.body.style.overflow = v ? 'hidden' : ''
})

watch([filter, displayType], () => {
  nextTick(() => {
    setupReveal()
    setupRing()
    updateProgress()
  })
})

watch(decorated, () => {
  nextTick(() => {
    setupReveal()
    setupRing()
    updateProgress()
  })
})

onMounted(() => {
  loadHonorDisplay()
  nextTick(() => {
    setupReveal()
    setupRing()
    updateProgress()
  })
  window.addEventListener('scroll', onScroll, { passive: true })
  window.addEventListener('resize', onResize)
  window.addEventListener('keydown', onKey)
  ringRaf = requestAnimationFrame(ringLoop)
})

onBeforeUnmount(() => {
  cancelAnimationFrame(ringRaf)
  Object.values(countRaf).forEach((id) => cancelAnimationFrame(id))
  revealObserver?.disconnect()
  window.removeEventListener('scroll', onScroll)
  window.removeEventListener('resize', onResize)
  window.removeEventListener('keydown', onKey)
  document.body.style.overflow = ''
})
</script>

<template>
  <div ref="rootRef" class="section hw-page">
    <div class="page-container">
      <!-- 页头 -->
      <header class="hw-hero">
        <p class="hw-eyebrow">HONORS &amp; CERTIFICATES</p>
        <h1 class="hw-title">荣誉<em>墙</em></h1>
        <span class="hw-title-line" />
        <p class="hw-sub">被认可的努力，都有迹可循。</p>
        <div class="hw-stats">
          <div class="hw-stat">
            <strong>{{ pad(displayedHonor) }}</strong>
            <span>项荣誉</span>
          </div>
          <i class="hw-stat-divider" />
          <div class="hw-stat">
            <strong>{{ pad(displayedCert) }}</strong>
            <span>份证书</span>
          </div>
          <i class="hw-stat-divider" />
          <div class="hw-stat">
            <strong class="hw-years">{{ yearRange }}</strong>
            <span>持续积累</span>
          </div>
        </div>
      </header>

      <!-- 筛选 -->
      <div class="hw-toolbar">
        <div class="hw-filters">
          <button
            v-for="f in filterOptions"
            :key="f.key"
            type="button"
            :class="{ on: filter === f.key }"
            @click="filter = f.key"
          >
            {{ f.label }} <em>{{ f.count }}</em>
          </button>
        </div>
        <span class="hw-total">共 {{ filtered.length }} 项</span>
      </div>

      <el-empty v-if="!filtered.length" description="暂无荣誉或证书" />

      <!-- 时间轴 -->
      <div v-else-if="displayType === 'timeline'" ref="timelineRef" class="hw-timeline">
        <span class="hw-tl-line"><span class="hw-tl-progress" :style="{ height: progress + '%' }" /></span>

        <article
          v-for="(h, i) in filtered"
          :key="h.key"
          class="hw-tl-item"
          :class="{ reverse: i % 2 === 1, in: revealed.has(h.key) }"
          :data-type="h.type"
          :data-key="h.key"
        >
          <div class="hw-tl-date">
            <strong>{{ h.year }}</strong>
            <small v-if="h.sub">{{ h.sub }}</small>
            <span class="hw-type" :class="h.type">{{ h.levelText }}</span>
          </div>
          <div class="hw-tl-node"><i /></div>
          <div class="hw-tl-card-wrap">
            <button type="button" class="hw-card" @click="open(h)">
              <span class="hw-thumb"><CertThumb :type="h.type" /></span>
              <span class="hw-card-body">
                <span class="hw-card-type">{{ h.levelText }}</span>
                <strong class="hw-card-title">{{ h.title }}</strong>
                <span class="hw-card-desc">{{ h.description }}</span>
                <span class="hw-card-more">
                  查看证书
                  <svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M5 12h14M13 6l6 6-6 6" /></svg>
                </span>
              </span>
            </button>
          </div>
        </article>

        <div v-if="filtered.length" class="hw-tl-end"><i />持续积累 · 未完待续</div>
      </div>

      <!-- 荣誉墙 -->
      <div v-else-if="displayType === 'grid'" class="hw-grid">
        <article
          v-for="h in filtered"
          :key="h.key"
          class="hw-g-card"
          :class="[h.type, { in: revealed.has(h.key) }]"
          :data-key="h.key"
          tabindex="0"
          role="button"
          @click="open(h)"
          @keydown.enter="open(h)"
          @keydown.space.prevent="open(h)"
        >
          <div class="hw-g-stage">
            <span class="hw-thumb hw-thumb-lg"><CertThumb :type="h.type" size="lg" /></span>
          </div>
          <div class="hw-g-body">
            <div class="hw-g-top">
              <span class="hw-type" :class="h.type">{{ h.levelText }}</span>
              <span class="hw-g-date">{{ h.date }}</span>
            </div>
            <strong class="hw-g-title">{{ h.title }}</strong>
            <p class="hw-g-desc">{{ h.description }}</p>
            <div class="hw-g-foot"><span>点击查看证书</span><span class="more">→</span></div>
          </div>
        </article>
      </div>

      <!-- 环形 -->
      <div
        v-else
        ref="ringStageRef"
        class="hw-ring-stage"
        @mouseenter="ringPaused = true"
        @mouseleave="ringPaused = false"
        @focusin="ringPaused = true"
        @focusout="ringPaused = false"
      >
        <span class="hw-ring-orbit" :style="{ width: ringW + 'px', height: ringH + 'px' }" />
        <div class="hw-ring-core" aria-hidden="true"><span>HONORS<br />ARCHIVE</span></div>
        <div ref="ringItemsRef" class="hw-ring-items">
          <button
            v-for="h in filtered"
            :key="h.key"
            type="button"
            class="hw-ring-card"
            :class="h.type"
            :data-key="h.key"
            @click="open(h)"
          >
            <span class="hw-ring-inner">
              <span class="hw-ring-head">
                <span class="hw-type" :class="h.type">{{ h.levelText }}</span>
                <span class="hw-ring-date">{{ h.date }}</span>
              </span>
              <span class="hw-thumb hw-thumb-ring"><CertThumb :type="h.type" /></span>
              <strong class="hw-ring-title">{{ h.title }}</strong>
            </span>
          </button>
        </div>
        <p class="hw-ring-hint">鼠标移入暂停 · 点击证书查看大图</p>
      </div>
    </div>

    <!-- 证书灯箱 -->
    <Teleport to="body">
      <Transition name="hw-lb">
        <div v-if="active" class="hw-lightbox" @click.self="close">
          <div class="hw-lb-panel" role="dialog" aria-modal="true" aria-label="证书预览">
            <button type="button" class="hw-lb-close" aria-label="关闭" @click="close">×</button>
            <div class="hw-lb-stage">
              <div class="hw-lb-sheet" :class="active.type">
                <p class="hw-lb-en">CERTIFICATE</p>
                <h3>{{ active.title }}</h3>
                <p class="hw-lb-desc">{{ active.description }}</p>
                <span class="hw-lb-seal">★</span>
              </div>
            </div>
            <div class="hw-lb-meta">
              <span class="hw-type" :class="active.type">{{ active.levelText }}</span>
              <span>{{ active.date }}</span>
              <span class="hw-lb-hint">证书图片将在后台上传后展示</span>
            </div>
          </div>
        </div>
      </Transition>
    </Teleport>
  </div>
</template>

<style scoped>
.hw-page {
  padding-top: 34px;
}

/* ================= 页头 ================= */
.hw-hero {
  position: relative;
  text-align: center;
  padding: 18px 0 8px;
}

.hw-eyebrow {
  display: inline-flex;
  align-items: center;
  gap: 9px;
  margin: 0 0 16px;
  font-family: Consolas, monospace;
  font-size: 10.5px;
  letter-spacing: 0.24em;
  color: #94a3b8;
}

.hw-eyebrow::before,
.hw-eyebrow::after {
  content: '';
  width: 24px;
  height: 1px;
  background: #cbd5e1;
}

.hw-title {
  margin: 0;
  font-size: clamp(38px, 5vw, 54px);
  line-height: 1.1;
  letter-spacing: 0.08em;
  color: var(--text-main, #1f2937);
}

.hw-title em {
  font-style: normal;
  color: #d97706;
}

.hw-title-line {
  display: block;
  width: 72px;
  height: 3px;
  margin: 16px auto 0;
  border-radius: 2px;
  background: linear-gradient(90deg, var(--primary, #2563eb), #f59e0b);
  transform-origin: center;
  animation: hw-line-in 0.9s 0.2s cubic-bezier(0.22, 0.61, 0.36, 1) both;
}

@keyframes hw-line-in {
  from { transform: scaleX(0); }
  to { transform: scaleX(1); }
}

.hw-sub {
  margin: 14px 0 0;
  font-size: 14px;
  color: var(--text-sub, #6b7280);
  letter-spacing: 0.03em;
}

.hw-stats {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 32px;
  margin-top: 28px;
}

.hw-stat strong {
  display: block;
  font-family: Georgia, 'Times New Roman', serif;
  font-size: 32px;
  line-height: 1;
  color: #334155;
}

.hw-stat strong.hw-years {
  font-size: 26px;
  letter-spacing: 0.01em;
}

.hw-stat span {
  display: block;
  margin-top: 6px;
  font-size: 11px;
  letter-spacing: 0.16em;
  color: #94a3b8;
}

.hw-stat-divider {
  width: 1px;
  height: 36px;
  background: #e2e8f0;
}

/* ================= 筛选 ================= */
.hw-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  margin: 30px 0 26px;
  flex-wrap: wrap;
}

.hw-filters {
  display: inline-flex;
  padding: 4px;
  gap: 2px;
  background: #eef2f7;
  border-radius: 999px;
}

.hw-filters button {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  padding: 8px 18px;
  border: none;
  border-radius: 999px;
  background: transparent;
  color: #64748b;
  font-family: inherit;
  font-size: 13px;
  cursor: pointer;
  transition: background 0.22s ease, color 0.22s ease, box-shadow 0.22s ease;
}

.hw-filters button em {
  font-style: normal;
  font-size: 10.5px;
  opacity: 0.65;
}

.hw-filters button:hover {
  color: #334155;
}

.hw-filters button.on {
  background: #fff;
  color: #1f2937;
  font-weight: 600;
  box-shadow: 0 3px 10px rgba(15, 23, 42, 0.08);
}

.hw-total {
  font-size: 12px;
  color: #94a3b8;
}

/* ================= 通用类型标签 ================= */
.hw-type {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  padding: 3px 9px;
  border-radius: 10px;
  font-size: 10.5px;
  font-weight: 600;
  line-height: 1.4;
}

.hw-type::before {
  content: '';
  width: 5px;
  height: 5px;
  border-radius: 50%;
  background: currentColor;
}

.hw-type.honor { color: #b45309; background: #fff7ed; }
.hw-type.cert { color: #2563eb; background: #eff6ff; }

/* ================= 缩略图容器 ================= */
.hw-thumb {
  display: flex;
  flex: 0 0 118px;
  width: 118px;
  height: 84px;
}

.hw-thumb-lg {
  flex: none;
  width: 190px;
  height: 132px;
}

.hw-thumb-ring {
  flex: none;
  width: 100%;
  height: 100px;
  margin-bottom: 9px;
}

/* ================= 时间轴 ================= */
.hw-timeline {
  position: relative;
  padding: 8px 0 18px;
}

.hw-tl-line {
  position: absolute;
  left: 50%;
  top: 0;
  bottom: 0;
  width: 2px;
  transform: translateX(-50%);
  background: #e8edf5;
  border-radius: 2px;
  overflow: hidden;
}

.hw-tl-progress {
  display: block;
  width: 100%;
  height: 0;
  background: linear-gradient(180deg, #60a5fa, #f59e0b);
  transition: height 0.12s linear;
}

.hw-tl-item {
  display: grid;
  grid-template-columns: 1fr 76px 1fr;
  align-items: center;
  padding: 17px 0;
}

.hw-tl-date {
  grid-column: 1;
  justify-self: end;
  text-align: right;
  padding-right: 24px;
  opacity: 0;
  transform: translateX(-14px);
  transition: opacity 0.6s 0.12s, transform 0.6s 0.12s;
}

.hw-tl-date strong {
  font-family: Georgia, serif;
  font-size: 30px;
  font-weight: 600;
  color: #475569;
}

.hw-tl-date small {
  display: block;
  margin-top: 2px;
  font-size: 11px;
  letter-spacing: 0.14em;
  color: #94a3b8;
}

.hw-tl-date .hw-type {
  margin-top: 8px;
}

.hw-tl-node {
  grid-column: 2;
  display: flex;
  justify-content: center;
  position: relative;
}

.hw-tl-node i {
  width: 11px;
  height: 11px;
  border-radius: 50%;
  background: #fff;
  border: 2px solid #cbd5e1;
  z-index: 2;
  transition: 0.35s ease;
}

.hw-tl-node::before {
  content: '';
  position: absolute;
  top: 50%;
  left: 50%;
  width: 11px;
  height: 11px;
  border-radius: 50%;
  transform: translate(-50%, -50%);
  background: var(--hw-ring, transparent);
  opacity: 0;
}

.hw-tl-card-wrap {
  grid-column: 3;
  padding-left: 24px;
}

.hw-tl-item.reverse .hw-tl-date {
  grid-column: 3;
  justify-self: start;
  text-align: left;
  padding: 0 0 0 24px;
}

.hw-tl-item.reverse .hw-tl-card-wrap {
  grid-column: 1;
  padding: 0 24px 0 0;
}

.hw-tl-item[data-type='honor'] { --hw-accent: #d97706; --hw-accent-soft: #fde68a; --hw-ring: rgba(217, 119, 6, 0.16); }
.hw-tl-item[data-type='cert'] { --hw-accent: #2563eb; --hw-accent-soft: #bfdbfe; --hw-ring: rgba(37, 99, 235, 0.16); }

.hw-tl-item .hw-card {
  opacity: 0;
  transform: translateX(34px) scale(0.98);
}

.hw-tl-item.reverse .hw-card {
  transform: translateX(-34px) scale(0.98);
}

.hw-tl-item.in .hw-tl-date {
  opacity: 1;
  transform: none;
}

.hw-tl-item.in .hw-card {
  opacity: 1;
  transform: none;
  transition: opacity 0.6s cubic-bezier(0.22, 0.61, 0.36, 1), transform 0.6s cubic-bezier(0.22, 0.61, 0.36, 1), box-shadow 0.3s, border-color 0.3s;
}

.hw-tl-item.in .hw-tl-node i {
  background: var(--hw-accent);
  border-color: var(--hw-accent);
  box-shadow: 0 0 0 5px var(--hw-ring);
}

.hw-tl-item.in .hw-tl-node::before {
  animation: hw-node-pop 0.8s 0.1s cubic-bezier(0.22, 0.61, 0.36, 1) forwards;
}

@keyframes hw-node-pop {
  0% { opacity: 0.7; transform: translate(-50%, -50%) scale(1); }
  100% { opacity: 0; transform: translate(-50%, -50%) scale(3.2); }
}

/* 时间轴卡片 */
.hw-card {
  display: flex;
  gap: 14px;
  width: 100%;
  padding: 14px;
  text-align: left;
  background: #fff;
  border: 1px solid #e9edf5;
  border-radius: 16px;
  box-shadow: 0 6px 18px rgba(15, 23, 42, 0.035);
  cursor: pointer;
  position: relative;
  overflow: hidden;
}

.hw-card::after {
  content: '';
  position: absolute;
  inset: 0;
  border-radius: inherit;
  box-shadow: inset 0 0 0 1px transparent;
  transition: 0.3s ease;
  pointer-events: none;
}

.hw-card:hover {
  transform: translateY(-4px);
  box-shadow: 0 16px 36px rgba(15, 23, 42, 0.1);
  border-color: var(--hw-accent-soft);
}

.hw-tl-item.in .hw-card:hover {
  transform: translateY(-4px);
}

.hw-card:hover::after {
  box-shadow: inset 0 0 0 1px var(--hw-accent-soft);
}

.hw-card:hover .hw-thumb :deep(.cert-thumb) {
  transform: rotate(0deg) scale(1.04);
  box-shadow: 0 10px 22px rgba(15, 23, 42, 0.12);
}

.hw-card-body {
  min-width: 0;
  flex: 1;
  display: flex;
  flex-direction: column;
  justify-content: center;
}

.hw-card-type {
  font-size: 10.5px;
  letter-spacing: 0.12em;
  font-weight: 600;
  color: var(--hw-accent);
}

.hw-card-title {
  margin-top: 5px;
  font-size: 15.5px;
  line-height: 1.45;
  color: #1f2937;
}

.hw-card-desc {
  margin-top: 7px;
  font-size: 12.5px;
  line-height: 1.65;
  color: var(--text-sub, #6b7280);
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.hw-card-more {
  margin-top: 9px;
  display: inline-flex;
  align-items: center;
  gap: 5px;
  font-size: 11.5px;
  color: var(--hw-accent);
  opacity: 0.78;
  transition: 0.25s ease;
}

.hw-card-more svg { transition: transform 0.25s ease; }

.hw-card:hover .hw-card-more { opacity: 1; }
.hw-card:hover .hw-card-more svg { transform: translateX(3px); }

/* ================= 荣誉墙 ================= */
.hw-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 22px;
}

.hw-g-card {
  --hw-accent: #d97706;
  --hw-accent-soft: #fde68a;
  --hw-tint: #fff8ec;
  display: flex;
  flex-direction: column;
  background: #fff;
  border: 1px solid #e9edf5;
  border-radius: 18px;
  overflow: hidden;
  cursor: pointer;
  position: relative;
  box-shadow: 0 8px 22px rgba(15, 23, 42, 0.04);
  opacity: 0;
  transform: translateY(22px) scale(0.98);
  transition: opacity 0.55s cubic-bezier(0.22, 0.61, 0.36, 1), transform 0.55s cubic-bezier(0.22, 0.61, 0.36, 1), box-shadow 0.3s, border-color 0.3s;
}

.hw-g-card.cert {
  --hw-accent: #2563eb;
  --hw-accent-soft: #bfdbfe;
  --hw-tint: #f2f8ff;
}

.hw-g-card.in {
  opacity: 1;
  transform: none;
}

.hw-g-card:hover {
  transform: translateY(-6px);
  box-shadow: 0 20px 44px rgba(15, 23, 42, 0.11);
  border-color: var(--hw-accent-soft);
}

.hw-g-stage {
  position: relative;
  padding: 26px 20px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(145deg, var(--hw-tint), #fff 72%);
  border-bottom: 1px solid #f1f4fa;
  overflow: hidden;
}

.hw-g-stage::after {
  content: '';
  position: absolute;
  width: 190px;
  height: 190px;
  right: -60px;
  top: -70px;
  border-radius: 50%;
  border: 1px dashed rgba(148, 163, 184, 0.22);
}

.hw-g-card:hover .hw-thumb-lg :deep(.cert-thumb) {
  transform: rotate(0deg) scale(1.05);
  box-shadow: 0 12px 26px rgba(15, 23, 42, 0.14);
}

.hw-g-body {
  display: flex;
  flex-direction: column;
  flex: 1;
  padding: 15px 18px 18px;
}

.hw-g-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
}

.hw-g-date {
  font-family: Georgia, serif;
  font-size: 12px;
  letter-spacing: 0.04em;
  color: #94a3b8;
}

.hw-g-title {
  margin-top: 7px;
  font-size: 15.5px;
  line-height: 1.45;
  color: #1f2937;
}

.hw-g-desc {
  margin: 7px 0 0;
  font-size: 12.5px;
  line-height: 1.65;
  color: var(--text-sub, #6b7280);
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.hw-g-foot {
  margin-top: auto;
  padding-top: 12px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 11.5px;
  color: #94a3b8;
}

.hw-g-foot .more { color: var(--hw-accent); }

/* ================= 环形 ================= */
.hw-ring-stage {
  position: relative;
  height: 620px;
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: hidden;
  border-radius: 24px;
  border: 1px solid rgba(233, 237, 245, 0.9);
  background:
    radial-gradient(60% 52% at 50% 52%, rgba(255, 255, 255, 0.9) 0%, rgba(255, 255, 255, 0) 70%),
    radial-gradient(58% 46% at 50% 46%, rgba(37, 99, 235, 0.055), transparent 72%),
    radial-gradient(52% 40% at 50% 60%, rgba(245, 158, 11, 0.05), transparent 72%);
}

.hw-ring-orbit {
  position: absolute;
  left: 50%;
  top: 50%;
  transform: translate(-50%, -50%);
  border: 1px dashed rgba(148, 163, 184, 0.34);
  border-radius: 50%;
  pointer-events: none;
}

.hw-ring-orbit::after {
  content: '';
  position: absolute;
  inset: 26px 70px;
  border: 1px solid rgba(148, 163, 184, 0.14);
  border-radius: 50%;
}

.hw-ring-core {
  position: absolute;
  left: 50%;
  top: 50%;
  width: 120px;
  transform: translate(-50%, -50%);
  text-align: center;
  opacity: 0.55;
  pointer-events: none;
  z-index: 1;
}

.hw-ring-core::before {
  content: '';
  position: absolute;
  left: 50%;
  top: 50%;
  width: 150px;
  height: 150px;
  transform: translate(-50%, -50%);
  border-radius: 50%;
  background: radial-gradient(circle, rgba(37, 99, 235, 0.1), rgba(245, 158, 11, 0.04) 55%, transparent 72%);
  z-index: -1;
}

.hw-ring-core span {
  font-family: Consolas, monospace;
  font-size: 9.5px;
  line-height: 1.9;
  letter-spacing: 0.3em;
  color: #b3bdcb;
}

.hw-ring-items {
  position: absolute;
  inset: 0;
  -webkit-mask-image: linear-gradient(90deg, transparent 0, #000 12%, #000 88%, transparent 100%);
  mask-image: linear-gradient(90deg, transparent 0, #000 12%, #000 88%, transparent 100%);
}

.hw-ring-card {
  position: absolute;
  left: 50%;
  top: 50%;
  width: 162px;
  height: 212px;
  padding: 0;
  border: none;
  background: transparent;
  cursor: pointer;
  transform: translate(-50%, -50%);
  will-change: transform, opacity;
  opacity: 0;
  outline: none;
}

.hw-ring-card.honor { --hw-accent: #d97706; --hw-accent-soft: #fde68a; }
.hw-ring-card.cert { --hw-accent: #2563eb; --hw-accent-soft: #bfdbfe; }

.hw-ring-inner {
  display: flex;
  flex-direction: column;
  height: 100%;
  padding: 11px 11px 12px;
  overflow: hidden;
  text-align: left;
  background: #fff;
  border: 1px solid #e9edf5;
  border-radius: 16px;
  box-shadow: 0 12px 28px rgba(15, 23, 42, 0.08);
  transition: transform 0.26s cubic-bezier(0.22, 0.61, 0.36, 1), box-shadow 0.26s, border-color 0.26s;
}

.hw-ring-card:hover .hw-ring-inner,
.hw-ring-card:focus-visible .hw-ring-inner {
  transform: translateY(-6px) scale(1.035);
  box-shadow: 0 24px 48px rgba(15, 23, 42, 0.16);
  border-color: var(--hw-accent-soft);
}

.hw-ring-card.is-front .hw-ring-inner {
  border-color: var(--hw-accent-soft);
  box-shadow: 0 20px 44px rgba(15, 23, 42, 0.14);
}

.hw-ring-card:focus-visible .hw-ring-inner {
  outline: 2px solid var(--hw-accent);
  outline-offset: 2px;
}

.hw-ring-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 6px;
  margin-bottom: 8px;
}

.hw-ring-head .hw-type {
  font-size: 9.5px;
  padding: 2px 7px;
  border-radius: 8px;
}

.hw-ring-date {
  font-family: Georgia, serif;
  font-size: 10.5px;
  color: #9aa7bd;
}

.hw-ring-card:hover .hw-thumb-ring :deep(.cert-thumb) {
  transform: rotate(-0.6deg) scale(1.02);
}

.hw-ring-title {
  font-size: 12.5px;
  line-height: 1.5;
  color: #1f2937;
  font-weight: 600;
  display: -webkit-box;
  -webkit-line-clamp: 3;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.hw-ring-hint {
  position: absolute;
  bottom: 16px;
  left: 50%;
  transform: translateX(-50%);
  margin: 0;
  font-size: 11.5px;
  color: #94a3b8;
  white-space: nowrap;
  z-index: 30;
}

/* ================= 底部 ================= */
.hw-tl-end {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 10px;
  padding: 30px 0 0;
  color: #94a3b8;
  font-size: 12px;
  letter-spacing: 0.14em;
}

.hw-tl-end i {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: #cbd5e1;
  animation: hw-end-pulse 2.4s infinite;
}

@keyframes hw-end-pulse {
  0%, 100% { box-shadow: 0 0 0 0 rgba(148, 163, 184, 0.3); }
  50% { box-shadow: 0 0 0 6px rgba(148, 163, 184, 0); }
}

/* ================= 灯箱 ================= */
.hw-lightbox {
  position: fixed;
  inset: 0;
  z-index: 2000;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 24px;
  background: rgba(15, 23, 42, 0.48);
  backdrop-filter: blur(7px);
}

.hw-lb-panel {
  position: relative;
  width: min(620px, 100%);
  padding: 18px 18px 16px;
  background: #fff;
  border-radius: 20px;
  box-shadow: 0 40px 100px rgba(15, 23, 42, 0.35);
}

.hw-lb-close {
  position: absolute;
  top: 10px;
  right: 12px;
  z-index: 3;
  width: 32px;
  height: 32px;
  border: none;
  border-radius: 50%;
  background: #f1f5f9;
  color: #64748b;
  font-size: 19px;
  cursor: pointer;
  transition: 0.2s ease;
}

.hw-lb-close:hover {
  background: #e2e8f0;
  color: #1f2937;
}

.hw-lb-stage {
  padding: 26px;
  border-radius: 14px;
  background: linear-gradient(145deg, #f8fafc, #eef2f8);
}

.hw-lb-sheet {
  position: relative;
  aspect-ratio: 4 / 2.7;
  padding: 22px;
  border: 1px solid #e7dcc2;
  border-radius: 8px;
  background: linear-gradient(160deg, #fffdf5, #fdf6e5);
  box-shadow: 0 18px 40px rgba(120, 80, 20, 0.14);
}

.hw-lb-sheet.cert {
  border-color: #d9e6fa;
  background: linear-gradient(160deg, #f9fcff, #edf5ff);
  box-shadow: 0 18px 40px rgba(30, 90, 180, 0.14);
}

.hw-lb-sheet::before {
  content: '';
  position: absolute;
  inset: 8px;
  border: 1px solid rgba(180, 83, 9, 0.2);
  border-radius: 5px;
}

.hw-lb-sheet.cert::before {
  border-color: rgba(37, 99, 235, 0.2);
}

.hw-lb-en {
  position: relative;
  margin: 6px 0 0;
  text-align: center;
  font-family: Georgia, serif;
  font-size: 10px;
  letter-spacing: 0.3em;
  color: #b8a888;
}

.hw-lb-sheet h3 {
  position: relative;
  margin: 12px 0 0;
  text-align: center;
  font-size: clamp(17px, 2.2vw, 22px);
  letter-spacing: 0.04em;
  color: #1f2937;
}

.hw-lb-desc {
  position: relative;
  margin: 10px 0 0;
  text-align: center;
  font-size: 12px;
  line-height: 1.8;
  color: #8a8272;
}

.hw-lb-seal {
  position: absolute;
  right: 26px;
  bottom: 22px;
  width: 64px;
  height: 64px;
  display: flex;
  align-items: center;
  justify-content: center;
  border: 2px solid rgba(220, 38, 38, 0.55);
  border-radius: 50%;
  color: rgba(220, 38, 38, 0.7);
  font-size: 24px;
  transform: rotate(-12deg);
}

.hw-lb-sheet.cert .hw-lb-seal {
  border-color: rgba(37, 99, 235, 0.5);
  color: rgba(37, 99, 235, 0.65);
}

.hw-lb-meta {
  display: flex;
  align-items: center;
  gap: 14px;
  margin-top: 12px;
  padding: 0 4px;
  font-size: 12px;
  color: #94a3b8;
}

.hw-lb-hint {
  margin-left: auto;
  font-size: 11px;
  color: #b6c0d0;
}

.hw-lb-enter-active,
.hw-lb-leave-active {
  transition: opacity 0.28s ease;
}

.hw-lb-enter-active .hw-lb-panel,
.hw-lb-leave-active .hw-lb-panel {
  transition: transform 0.28s cubic-bezier(0.22, 0.61, 0.36, 1);
}

.hw-lb-enter-from,
.hw-lb-leave-to {
  opacity: 0;
}

.hw-lb-enter-from .hw-lb-panel,
.hw-lb-leave-to .hw-lb-panel {
  transform: translateY(18px) scale(0.97);
}

/* ================= 响应式 ================= */
@media (max-width: 960px) {
  .hw-grid { grid-template-columns: repeat(2, minmax(0, 1fr)); }
  .hw-stats { gap: 22px; }
}

@media (max-width: 820px) {
  .hw-page { padding-top: 20px; }
  .hw-tl-line { left: 20px; transform: none; }
  .hw-tl-item,
  .hw-tl-item.reverse {
    grid-template-columns: 40px 1fr;
    padding: 14px 0;
  }
  .hw-tl-node {
    grid-column: 1;
    grid-row: 1 / span 2;
    align-items: flex-start;
    padding-top: 4px;
  }
  .hw-tl-date,
  .hw-tl-item.reverse .hw-tl-date {
    grid-column: 2;
    grid-row: 1;
    justify-self: start;
    text-align: left;
    padding: 0 0 8px;
    opacity: 1;
    transform: none;
  }
  .hw-tl-date strong { font-size: 24px; }
  .hw-tl-date small,
  .hw-tl-date .hw-type { display: inline-block; margin: 0 8px 0 0; }
  .hw-tl-card-wrap,
  .hw-tl-item.reverse .hw-tl-card-wrap {
    grid-column: 2;
    grid-row: 2;
    padding: 0;
  }
  .hw-tl-item .hw-card,
  .hw-tl-item.reverse .hw-card { transform: translateY(18px); }
}

@media (max-width: 640px) {
  .hw-hero { padding-top: 8px; }
  .hw-stats { gap: 16px; }
  .hw-stat strong { font-size: 26px; }
  .hw-stat strong.hw-years { font-size: 21px; }
  .hw-stat span { font-size: 10.5px; letter-spacing: 0.1em; }
  .hw-toolbar { margin: 24px 0 20px; }
  .hw-grid { grid-template-columns: 1fr; }
  .hw-card { gap: 11px; padding: 12px; }
  .hw-thumb { flex-basis: 96px; width: 96px; height: 70px; }
  .hw-card-title { font-size: 14.5px; }
  .hw-card-desc { -webkit-line-clamp: 2; }
  .hw-ring-stage { height: 480px; border-radius: 20px; }
  .hw-ring-card { width: 104px; height: 146px; }
  .hw-ring-inner { padding: 8px; border-radius: 13px; }
  .hw-ring-head { margin-bottom: 6px; }
  .hw-ring-head .hw-type { font-size: 8.5px; padding: 2px 6px; }
  .hw-ring-date { font-size: 9px; }
  .hw-thumb-ring { height: 64px; margin-bottom: 6px; }
  .hw-ring-title { font-size: 10.5px; line-height: 1.4; -webkit-line-clamp: 2; }
  .hw-ring-core { display: none; }
  .hw-ring-hint {
    width: 90%;
    white-space: normal;
    text-align: center;
    line-height: 1.5;
    bottom: 10px;
    font-size: 10.5px;
  }
  .hw-lb-stage { padding: 14px; }
  .hw-lb-sheet { padding: 16px; }
  .hw-lb-seal { right: 14px; bottom: 14px; width: 48px; height: 48px; font-size: 18px; }
  .hw-lb-hint { display: none; }
}

@media (prefers-reduced-motion: reduce) {
  .hw-title-line { animation: none; transform: scaleX(1); }
  .hw-tl-date,
  .hw-card,
  .hw-g-card { transition-duration: 0.01ms; }
  .hw-tl-item.in .hw-tl-node::before { animation: none; }
}
</style>
