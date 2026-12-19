<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref } from 'vue'

/**
 * 交互式点阵 Canvas 背景（浅色雾光主题）：
 * - 静置时斜向淡彩光波周期扫过 + 微呼吸起伏
 * - 鼠标邻近点亮（品牌蓝紫）并轻推，快速划过推得更远，弹性回位
 * - 点击触发冲击波
 * - 离屏自动暂停渲染；系统开启「减少动态效果」时降级为静态点阵
 */
const hostEl = ref<HTMLElement>()
const canvasEl = ref<HTMLCanvasElement>()

const SP = 30
const BASE_R = 1.6
const PROX = 150
const BASE = hex('#ccd7e6')
const HOVER1 = hex('#6d9eeb')
const HOVER2 = hex('#9f86f0')
const WAVE1 = hex('#a9c6ef')
const WAVE2 = hex('#c9bcf4')
const BASE_ALPHA = 0.32
const WAVE_STRENGTH = 0.5

interface Dot {
  x0: number
  y0: number
  ox: number
  oy: number
  vx: number
  vy: number
}
interface Shock {
  x: number
  y: number
  t: number
}

let ctx: CanvasRenderingContext2D | null = null
let W = 0
let H = 0
let dots: Dot[] = []
let shocks: Shock[] = []
let raf = 0
let running = false
let inView = true
let reducedMotion = false
const mouse = { x: -9999, y: -9999, vx: 0, vy: 0 }

function hex(c: string): [number, number, number] {
  return [parseInt(c.slice(1, 3), 16), parseInt(c.slice(3, 5), 16), parseInt(c.slice(5, 7), 16)]
}

function resize() {
  const host = hostEl.value
  const canvas = canvasEl.value
  if (!host || !canvas) return
  const dpr = Math.min(window.devicePixelRatio || 1, 2)
  W = host.clientWidth
  H = host.clientHeight
  canvas.width = W * dpr
  canvas.height = H * dpr
  ctx?.setTransform(dpr, 0, 0, dpr, 0, 0)
  dots = []
  const cols = Math.ceil(W / SP) + 1
  const rows = Math.ceil(H / SP) + 1
  for (let j = 0; j < rows; j++)
    for (let i = 0; i < cols; i++) dots.push({ x0: i * SP + 8, y0: j * SP + 8, ox: 0, oy: 0, vx: 0, vy: 0 })
  if (reducedMotion) drawStatic()
}

function frame(now: number) {
  const t = now / 1000
  const c = ctx
  if (!c) return
  c.clearRect(0, 0, W, H)
  const mv = Math.min(28, Math.hypot(mouse.vx, mouse.vy))
  for (const d of dots) {
    const grad = d.x0 / W
    const hoverC = mix(HOVER1, HOVER2, grad)
    const waveC = mix(WAVE1, WAVE2, grad)
    const wave = Math.sin((d.x0 + d.y0) * 0.008 - t * 1.15)
    const waveAct = Math.max(0, wave - 0.86) / 0.14 * WAVE_STRENGTH
    const wob = Math.sin(t * 1.3 + d.x0 * 0.02 + d.y0 * 0.016)

    let hover = 0
    let tx = 0
    let ty = 0
    const dxm = d.x0 - mouse.x
    const dym = d.y0 - mouse.y
    const dm = Math.hypot(dxm, dym)
    if (dm < PROX) {
      const f = 1 - dm / PROX
      hover = f * f
      const push = hover * 14 + (mv / 28) * hover * 22
      if (dm > 0.01) {
        tx = (dxm / dm) * push
        ty = (dym / dm) * push
      }
    }
    for (const s of shocks) {
      const age = (now - s.t) / 1000
      const rr = age * 420
      const ds = Math.hypot(d.x0 - s.x, d.y0 - s.y)
      if (Math.abs(ds - rr) < 46) {
        const k = (1 - Math.abs(ds - rr) / 46) * Math.max(0, 1 - age / 1.1)
        hover = Math.max(hover, k)
        if (ds > 0.01) {
          tx += ((d.x0 - s.x) / ds) * k * 46
          ty += ((d.y0 - s.y) / ds) * k * 46
        }
      }
    }
    d.vx += (tx - d.ox) * 0.16
    d.vy += (ty - d.oy) * 0.16
    d.vx *= 0.78
    d.vy *= 0.78
    d.ox += d.vx
    d.oy += d.vy

    const x = d.x0 + d.ox + wob * 0.8
    const y = d.y0 + d.oy + Math.cos(t + d.y0 * 0.02) * 0.7
    const a = BASE_ALPHA + hover * 0.72 + waveAct * 0.5 + 0.05 * (wob * 0.5 + 0.5)
    // 颜色 = 底色 →(波束)淡彩雾光 →(鼠标)品牌亮色 两级混合
    let cr = BASE[0] + (waveC[0] - BASE[0]) * waveAct
    let cg = BASE[1] + (waveC[1] - BASE[1]) * waveAct
    let cb = BASE[2] + (waveC[2] - BASE[2]) * waveAct
    cr += (hoverC[0] - cr) * hover
    cg += (hoverC[1] - cg) * hover
    cb += (hoverC[2] - cb) * hover
    c.beginPath()
    c.fillStyle = `rgba(${cr | 0},${cg | 0},${cb | 0},${a})`
    c.arc(x, y, BASE_R + Math.max(hover, waveAct) * 1.1, 0, Math.PI * 2)
    c.fill()
  }
  shocks = shocks.filter((s) => now - s.t < 1200)
  mouse.vx *= 0.72
  mouse.vy *= 0.72
  raf = requestAnimationFrame(frame)
}

function mix(a: [number, number, number], b: [number, number, number], k: number): [number, number, number] {
  return [a[0] + (b[0] - a[0]) * k, a[1] + (b[1] - a[1]) * k, a[2] + (b[2] - a[2]) * k]
}

/** 减少动态效果：绘制一帧静态点阵 */
function drawStatic() {
  const c = ctx
  if (!c) return
  c.clearRect(0, 0, W, H)
  for (const d of dots) {
    c.beginPath()
    c.fillStyle = `rgba(${BASE[0]},${BASE[1]},${BASE[2]},${BASE_ALPHA})`
    c.arc(d.x0, d.y0, BASE_R, 0, Math.PI * 2)
    c.fill()
  }
}

function start() {
  if (running || reducedMotion || !inView) return
  running = true
  raf = requestAnimationFrame(frame)
}
function stop() {
  running = false
  cancelAnimationFrame(raf)
}

function onMove(e: MouseEvent) {
  const host = hostEl.value
  if (!host) return
  const r = host.getBoundingClientRect()
  const x = e.clientX - r.left
  const y = e.clientY - r.top
  mouse.vx = x - mouse.x
  mouse.vy = y - mouse.y
  mouse.x = x
  mouse.y = y
}
function onLeave() {
  mouse.x = -9999
  mouse.y = -9999
}
function onClick(e: MouseEvent) {
  const host = hostEl.value
  if (!host) return
  const r = host.getBoundingClientRect()
  shocks.push({ x: e.clientX - r.left, y: e.clientY - r.top, t: performance.now() })
}

let resizeObserver: ResizeObserver | null = null
let viewObserver: IntersectionObserver | null = null

onMounted(() => {
  const canvas = canvasEl.value
  if (!canvas) return
  ctx = canvas.getContext('2d')
  reducedMotion = window.matchMedia('(prefers-reduced-motion: reduce)').matches
  resize()

  const host = hostEl.value
  if (host) {
    host.addEventListener('mousemove', onMove, { passive: true })
    host.addEventListener('mouseleave', onLeave)
    host.addEventListener('click', onClick)
  }
  if ('ResizeObserver' in window && host) {
    resizeObserver = new ResizeObserver(resize)
    resizeObserver.observe(host)
  } else {
    window.addEventListener('resize', resize)
  }
  if ('IntersectionObserver' in window && host) {
    viewObserver = new IntersectionObserver(
      (entries) => {
        inView = entries[0]?.isIntersecting ?? true
        if (inView) start()
        else stop()
      },
      { threshold: 0.02 },
    )
    viewObserver.observe(host)
  }
  start()
})

onBeforeUnmount(() => {
  stop()
  const host = hostEl.value
  if (host) {
    host.removeEventListener('mousemove', onMove)
    host.removeEventListener('mouseleave', onLeave)
    host.removeEventListener('click', onClick)
  }
  resizeObserver?.disconnect()
  viewObserver?.disconnect()
})
</script>

<template>
  <div ref="hostEl" class="dot-grid-host">
    <canvas ref="canvasEl" class="dot-grid-canvas" />
    <slot />
  </div>
</template>

<style scoped>
.dot-grid-host {
  position: relative;
  overflow: hidden;
}

.dot-grid-canvas {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  pointer-events: none;
}
</style>
