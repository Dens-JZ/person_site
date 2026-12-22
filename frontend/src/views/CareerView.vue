<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  createCareerMap,
  deleteCareerMap,
  fetchCareerMaps,
  updateCareerMap,
  uploadBadgeImage,
  verifyOwnerToken,
} from '@/api/career'
import type { CareerMap, CareerNode } from '@/types/career'

const BRANCH_COLORS = ['#2563eb', '#059669', '#d97706', '#7c3aed', '#e11d48', '#0891b2', '#4f46e5', '#0d9488']
const BG_SWATCHES = ['#ffffff', '#eff6ff', '#ecfdf5', '#fffbeb', '#f5f3ff', '#fff1f2', '#ecfeff', '#f8fafc']
const NODE_ICONS = ['💻', '🧱', '⚡', '💚', '🛠️', '🚀', '📚', '📖', '🎧', '🎙️', '🌍', '🎯', '🔥', '✨', '🧠', '🎨', '🔒', '📦', '🗄️', '🌐', '📝', '⚙️', '📊', '🏆']
const BADGE_ICONS = ['👑', '🏆', '🏅', '🥇', '🥈', '🥉', '💎', '🌟', '🔥', '🛡️', '⚔️', '🎓', '🚀', '🎯', '💡', '🎖️']

const RARITY_LABEL: Record<string, string> = {
  bronze: '青铜',
  silver: '白银',
  gold: '黄金',
  legend: '传奇',
}

interface BadgeViewItem {
  title: string
  icon: string
  rarity: string
  rarityLabel: string
  desc: string
  condition: string
  done: number
  total: number
  unlocked: boolean
}

function isImageUrl(val?: string): boolean {
  if (!val) return false
  return val.startsWith('/') || val.startsWith('http://') || val.startsWith('https://') || val.startsWith('data:image/')
}

const maps = ref<CareerMap[]>([])
const loading = ref(true)
const saving = ref(false)
const isOwner = ref(false)
const currentMapId = ref('')
/** 默认展示逻辑图，切换后才展示左右脑图 */
const layoutMode = ref<'mindmap' | 'logic'>('logic')
const selectedNodeId = ref<string | null>(null)
const drawerOpen = ref(false)
const badgeUploading = ref(false)
const grandBadgeUploading = ref(false)

/* 徽章展示弹窗 */
const activeBadge = ref<BadgeViewItem | null>(null)
const badgeModalOpen = ref(false)

/* 新建目标弹窗 */
const goalDialogOpen = ref(false)
const newGoal = reactive({
  name: '',
  icon: '🎯',
  accent: '#2563eb',
  badgeTitle: '',
  badgeIcon: '🏆',
  badgeDesc: '',
})

/* 抽屉快捷输入 */
const newTaskText = ref('')

/* 庆祝弹窗 */
const trophyModal = reactive({
  open: false,
  icon: '🏆',
  title: '',
  desc: '',
})

/* 画布平移缩放 */
const shellRef = ref<HTMLElement>()
const nodesRef = ref<HTMLElement>()
const view = reactive({ x: 0, y: 0, scale: 1 })
let isPanning = false
let panStart = { x: 0, y: 0, vx: 0, vy: 0 }

interface PlacedNode {
  node: CareerNode
  x: number
  y: number
  depth: number
  side: 'left' | 'right' | 'center'
  color: string
  width: number
  parent: PlacedNode | null
}

interface PlacedEdge {
  from: PlacedNode
  to: PlacedNode
  color: string
  d: string
  strokeWidth: number
  lit: boolean
  dim: boolean
}

const currentMap = computed(() => maps.value.find((m) => m.id === currentMapId.value) || maps.value[0] || null)

function nodeStats(node?: CareerNode | null): { total: number; done: number; lit: boolean } {
  if (!node) return { total: 0, done: 0, lit: false }
  if (!node.children || !node.children.length) {
    return { total: 1, done: node.done ? 1 : 0, lit: !!node.done }
  }
  let total = 0
  let done = 0
  for (const c of node.children) {
    const s = nodeStats(c)
    total += s.total
    done += s.done
  }
  return { total, done, lit: total > 0 && done === total }
}

function countHiddenDescendants(node: CareerNode): number {
  if (!node.children || !node.children.length) return 0
  let count = node.children.length
  for (const ch of node.children) count += countHiddenDescendants(ch)
  return count
}

function findNodeAndParent(
  root: CareerNode,
  targetId: string,
  parent: CareerNode | null = null,
  branchColor = '#2563eb',
  depth = 0,
  path: string[] = [],
): { node: CareerNode; parent: CareerNode | null; color: string; depth: number; path: string[] } | null {
  const col = depth === 1 ? root.color || branchColor : branchColor
  const curPath = [...path, root.title]
  if (root.id === targetId) return { node: root, parent, color: col, depth, path: curPath }
  for (const c of root.children || []) {
    const r = findNodeAndParent(c, targetId, root, col, depth + 1, curPath)
    if (r) return r
  }
  return null
}

function setAllDone(node: CareerNode, val: boolean) {
  if (!node.children || !node.children.length) {
    node.done = val
    if (val) {
      node.completedAt = node.completedAt || new Date().toISOString().slice(0, 10)
      if (node.tasks) node.tasks.forEach((t) => (t.done = true))
    }
  } else {
    node.children.forEach((c) => setAllDone(c, val))
  }
}

const totalStats = computed(() => {
  let total = 0
  let done = 0
  let badges = 0
  for (const m of maps.value) {
    const s = nodeStats(m.root)
    total += s.total
    done += s.done
    if (s.lit) badges += 1
    for (const b of m.root?.children || []) {
      if (b.badgeName && nodeStats(b).lit) badges += 1
    }
  }
  return { total, done, badges }
})

const currentBadges = computed<BadgeViewItem[]>(() => {
  const m = currentMap.value
  if (!m || !m.root) return []
  const ms = nodeStats(m.root)
  const list: BadgeViewItem[] = [
    {
      title: m.grandBadge?.title || `${m.name}大勋章`,
      icon: m.grandBadge?.icon || '🏆',
      rarity: m.grandBadge?.rarity || 'legend',
      rarityLabel: RARITY_LABEL[m.grandBadge?.rarity || 'legend'] || '传奇',
      desc: m.grandBadge?.desc || `持之以恒地完成了「${m.name}」整条学习路径，值得铭记的里程碑。`,
      condition: '点亮全部技能节点解锁',
      done: ms.done,
      total: ms.total,
      unlocked: ms.lit,
    },
  ]
  for (const b of m.root.children || []) {
    if (!b.badgeName) continue
    const bs = nodeStats(b)
    const rarity = b.rarity || 'silver'
    list.push({
      title: b.badgeName,
      icon: b.badgeIcon || b.icon || '🏅',
      rarity,
      rarityLabel: RARITY_LABEL[rarity] || '成就',
      desc: b.badgeDesc || `系统掌握「${b.title}」分支下的全部知识点后获得。`,
      condition: `完成「${b.title}」解锁`,
      done: bs.done,
      total: bs.total,
      unlocked: bs.lit,
    })
  }
  return list
})

const unlockedBadgeCount = computed(() => currentBadges.value.filter((b) => b.unlocked).length)

/* ========= XMind 递归布局计算 ========= */
const layoutData = computed<{ nodes: PlacedNode[]; edges: PlacedEdge[] }>(() => {
  const m = currentMap.value
  if (!m || !m.root) return { nodes: [], edges: [] }

  const ROW_GAP = 50
  const BRANCH_GAP = 28
  const DX_MAIN = 152
  const DX_SUB = 68

  function measureHeight(node: CareerNode, depth: number): number {
    if (node.collapsed || !node.children || !node.children.length) return ROW_GAP
    let h = 0
    node.children.forEach((c, idx) => {
      h += measureHeight(c, depth + 1)
      if (idx > 0 && depth === 0) h += BRANCH_GAP
    })
    return Math.max(ROW_GAP, h)
  }

  function estimateWidth(node: CareerNode, depth: number): number {
    const len = Array.from(node.title || '').reduce((w, ch) => w + (ch.charCodeAt(0) > 255 ? 14 : 8), 0)
    if (depth === 0) return Math.max(186, len + 98)
    if (depth === 1) return Math.max(190, len + 148)
    return Math.max(132, len + 76)
  }

  const placed: PlacedNode[] = []
  const rawEdges: Array<{ from: PlacedNode; to: PlacedNode; color: string }> = []

  function layoutSubtree(
    node: CareerNode,
    startX: number,
    centerY: number,
    side: 'left' | 'right',
    color: string,
    depth: number,
    parent: PlacedNode | null,
  ) {
    const w = estimateWidth(node, depth)
    const item: PlacedNode = { node, x: startX, y: centerY, depth, side, color, width: w, parent }
    placed.push(item)
    if (parent) rawEdges.push({ from: parent, to: item, color })

    if (node.collapsed || !node.children || !node.children.length) return
    const totalH = node.children.reduce((s, c) => s + measureHeight(c, depth + 1), 0)
    let curY = centerY - totalH / 2
    const gapX = depth === 0 ? DX_MAIN : DX_SUB

    node.children.forEach((c) => {
      const ch = measureHeight(c, depth + 1)
      const cy = curY + ch / 2
      const nextX =
        side === 'right'
          ? depth === 0
            ? startX + w / 2 + gapX
            : startX + w + gapX
          : depth === 0
            ? startX - w / 2 - gapX
            : startX - w - gapX
      layoutSubtree(c, nextX, cy, side, depth === 0 ? c.color || color : color, depth + 1, item)
      curY += ch
    })
  }

  const rootItem: PlacedNode = {
    node: m.root,
    x: 0,
    y: 0,
    depth: 0,
    side: 'center',
    color: m.accent || '#2563eb',
    width: estimateWidth(m.root, 0),
    parent: null,
  }
  placed.push(rootItem)

  const mains = m.root.children || []
  let rightMains: CareerNode[] = []
  let leftMains: CareerNode[] = []
  if (layoutMode.value === 'logic') {
    rightMains = mains
  } else {
    mains.forEach((b, i) => (i % 2 === 0 ? rightMains : leftMains).push(b))
  }

  function layoutSide(list: CareerNode[], side: 'left' | 'right') {
    if (!list.length) return
    const totalH = list.reduce((s, b) => s + measureHeight(b, 1), 0) + BRANCH_GAP * (list.length - 1)
    let curY = -totalH / 2
    list.forEach((b, idx) => {
      const bh = measureHeight(b, 1)
      const cy = curY + bh / 2
      const bx = side === 'right' ? rootItem.width / 2 + DX_MAIN - 48 : -(rootItem.width / 2 + DX_MAIN - 48)
      const col = b.color || BRANCH_COLORS[idx % BRANCH_COLORS.length]
      layoutSubtree(b, bx, cy, side, col, 1, rootItem)
      curY += bh + BRANCH_GAP
    })
  }

  layoutSide(rightMains, 'right')
  layoutSide(leftMains, 'left')

  const edges: PlacedEdge[] = rawEdges.map((e) => {
    const fromLit = nodeStats(e.from.node).lit
    const toLit = nodeStats(e.to.node).lit
    const x1 =
      e.from.depth === 0
        ? e.to.side === 'right'
          ? e.from.x + e.from.width / 2 - 4
          : e.from.x - e.from.width / 2 + 4
        : e.to.side === 'right'
          ? e.from.x + e.from.width
          : e.from.x - e.from.width
    const x2 = e.to.x
    const y1 = e.from.y
    const y2 = e.to.y
    const cx = (x1 + x2) / 2
    return {
      ...e,
      d: `M ${x1} ${y1} C ${cx} ${y1}, ${cx} ${y2}, ${x2} ${y2}`,
      strokeWidth: e.from.depth === 0 ? 4.5 : e.to.depth === 2 ? 2.5 : 1.8,
      lit: toLit,
      dim: !toLit && !fromLit,
    }
  })

  return { nodes: placed, edges }
})

const selectedInfo = computed(() => {
  if (!currentMap.value || !selectedNodeId.value) return null
  return findNodeAndParent(currentMap.value.root, selectedNodeId.value)
})

const selectedStats = computed(() => nodeStats(selectedInfo.value?.node))
const selectedIsLeaf = computed(() => {
  const n = selectedInfo.value?.node
  return !n?.children || !n.children.length
})

/* ========= 持久化 ========= */
async function persistCurrentMap() {
  if (!isOwner.value || !currentMap.value) return
  saving.value = true
  try {
    await updateCareerMap(currentMap.value.id, {
      name: currentMap.value.name,
      icon: currentMap.value.icon,
      accent: currentMap.value.accent,
      sortOrder: currentMap.value.sortOrder,
      grandBadge: currentMap.value.grandBadge,
      root: currentMap.value.root,
    })
  } catch (err: any) {
    ElMessage.error(err?.message || '保存失败')
  } finally {
    saving.value = false
  }
}

let saveTimer: number | undefined
function debouncedPersist() {
  if (!isOwner.value) return
  if (saveTimer) window.clearTimeout(saveTimer)
  saveTimer = window.setTimeout(() => {
    void persistCurrentMap()
  }, 450)
}

/* ========= 数据加载 ========= */
async function initData() {
  loading.value = true
  try {
    const [list, owner] = await Promise.all([fetchCareerMaps(), verifyOwnerToken()])
    maps.value = list || []
    isOwner.value = owner
    if (maps.value.length && !currentMapId.value) {
      currentMapId.value = maps.value[0].id
    }
  } catch (err: any) {
    ElMessage.error(err?.message || '加载职业规划数据失败')
  } finally {
    loading.value = false
    nextTick(() => fitView())
  }
}

function selectMap(id: string) {
  currentMapId.value = id
  selectedNodeId.value = null
  drawerOpen.value = false
  nextTick(() => fitView())
}

function setLayout(mode: 'mindmap' | 'logic') {
  layoutMode.value = mode
  nextTick(() => fitView())
}

function expandAll(open: boolean) {
  const m = currentMap.value
  if (!m) return
  const walk = (n: CareerNode) => {
    n.collapsed = !open
    ;(n.children || []).forEach(walk)
  }
  ;(m.root.children || []).forEach((b) => {
    b.collapsed = !open
    if (open) (b.children || []).forEach(walk)
  })
  nextTick(() => fitView())
  if (isOwner.value) debouncedPersist()
}

function toggleCollapse(node: CareerNode) {
  node.collapsed = !node.collapsed
  if (isOwner.value) debouncedPersist()
}

/* ========= 画布平移与缩放 ========= */
function onCanvasMouseDown(e: MouseEvent) {
  const t = e.target as HTMLElement
  if (t.closest('.mm-node') || t.closest('.canvas-tools') || t.closest('.canvas-title-badge')) return
  isPanning = true
  panStart = { x: e.clientX, y: e.clientY, vx: view.x, vy: view.y }
  shellRef.value?.classList.add('panning')
}
function onWindowMouseMove(e: MouseEvent) {
  if (!isPanning) return
  view.x = panStart.vx + (e.clientX - panStart.x)
  view.y = panStart.vy + (e.clientY - panStart.y)
}
function onWindowMouseUp() {
  if (!isPanning) return
  isPanning = false
  shellRef.value?.classList.remove('panning')
}
function onCanvasWheel(e: WheelEvent) {
  e.preventDefault()
  const rect = shellRef.value?.getBoundingClientRect()
  if (!rect) return
  const mx = e.clientX - rect.left
  const my = e.clientY - rect.top
  const delta = e.deltaY < 0 ? 0.08 : -0.08
  const nextScale = Math.max(0.45, Math.min(1.6, view.scale + delta))
  const ratio = nextScale / view.scale
  view.x = mx - (mx - view.x) * ratio
  view.y = my - (my - view.y) * ratio
  view.scale = nextScale
}
function zoomBy(delta: number) {
  const rect = shellRef.value?.getBoundingClientRect()
  if (!rect) return
  const cx = rect.width / 2
  const cy = rect.height / 2
  const nextScale = Math.max(0.45, Math.min(1.6, view.scale + delta))
  const ratio = nextScale / view.scale
  view.x = cx - (cx - view.x) * ratio
  view.y = cy - (cy - view.y) * ratio
  view.scale = nextScale
}
function fitView() {
  const shell = shellRef.value
  const nodesEl = nodesRef.value
  if (!shell || !nodesEl) return
  const sRect = shell.getBoundingClientRect()
  const els = Array.from(nodesEl.querySelectorAll<HTMLElement>('.mm-node'))
  if (!els.length) return
  let minX = Infinity
  let maxX = -Infinity
  let minY = Infinity
  let maxY = -Infinity
  els.forEach((el) => {
    const l = parseFloat(el.style.left) || 0
    const t = parseFloat(el.style.top) || 0
    const w = el.offsetWidth || 120
    const h = el.offsetHeight || 36
    const isRoot = el.classList.contains('depth-0')
    const x0 = isRoot ? l - w / 2 : l
    minX = Math.min(minX, x0)
    maxX = Math.max(maxX, x0 + w)
    minY = Math.min(minY, t - h / 2)
    maxY = Math.max(maxY, t + h / 2)
  })
  const contentW = Math.max(100, maxX - minX)
  const contentH = Math.max(100, maxY - minY)
  const scale = Math.max(0.5, Math.min(1.06, Math.min((sRect.width - 104) / contentW, (sRect.height - 116) / contentH)))
  view.scale = scale
  view.x = sRect.width / 2 - ((minX + maxX) / 2) * scale
  view.y = sRect.height / 2 + 12 - ((minY + maxY) / 2) * scale
}

/* ========= 画布上直接点击「+」新建子节点 ========= */
function quickAddChildOnCanvas(parent: CareerNode, depth: number) {
  if (!isOwner.value) return
  if (!parent.children) parent.children = []
  parent.collapsed = false
  const newId = `n-${Date.now()}`
  const isMain = depth === 0
  const child: CareerNode = {
    id: newId,
    title: isMain ? '新技能分支' : '新子技能',
    done: false,
    tasks: [],
  }
  if (isMain) {
    child.icon = '✨'
    child.color = BRANCH_COLORS[parent.children.length % BRANCH_COLORS.length]
    child.bgColor = '#ffffff'
    child.badgeName = '新阶段徽章'
    child.badgeIcon = '🏅'
    child.rarity = 'silver'
    child.badgeDesc = '完成该分支下的全部节点即可解锁。'
  }
  parent.children.push(child)
  void persistCurrentMap()
  openNode(newId)
  ElMessage.success('已在画布中添加新节点，可直接修改名称与样式')
}

/* ========= 徽章展示弹窗 ========= */
function openBadgeShowcase(b: BadgeViewItem) {
  activeBadge.value = b
  badgeModalOpen.value = true
}

/* ========= 徽章图标上传 ========= */
async function onUploadBranchBadge(e: Event) {
  const input = e.target as HTMLInputElement
  const file = input.files?.[0]
  if (!file || !selectedInfo.value) return
  badgeUploading.value = true
  try {
    const url = await uploadBadgeImage(file)
    selectedInfo.value.node.badgeIcon = url
    await persistCurrentMap()
    ElMessage.success('徽章图标已上传')
  } catch (err: any) {
    ElMessage.error(err?.message || '上传失败')
  } finally {
    badgeUploading.value = false
    input.value = ''
  }
}

async function onUploadGrandBadge(e: Event) {
  const input = e.target as HTMLInputElement
  const file = input.files?.[0]
  if (!file || !currentMap.value) return
  grandBadgeUploading.value = true
  try {
    const url = await uploadBadgeImage(file)
    currentMap.value.grandBadge = { ...currentMap.value.grandBadge, icon: url }
    await persistCurrentMap()
    ElMessage.success('终极大勋章图标已上传')
  } catch (err: any) {
    ElMessage.error(err?.message || '上传失败')
  } finally {
    grandBadgeUploading.value = false
    input.value = ''
  }
}

/* ========= 节点交互 ========= */
function openNode(nodeId: string) {
  selectedNodeId.value = nodeId
  newTaskText.value = ''
  drawerOpen.value = true
}

function closeDrawer() {
  drawerOpen.value = false
  selectedNodeId.value = null
}

function quickToggleLit(nodeId: string) {
  if (!isOwner.value || !currentMap.value) return
  const found = findNodeAndParent(currentMap.value.root, nodeId)
  if (!found) return
  const beforeRootLit = nodeStats(currentMap.value.root).lit
  const beforeBranchLit =
    found.depth === 1 ? nodeStats(found.node).lit : found.parent ? nodeStats(found.parent).lit : false
  const cur = nodeStats(found.node).lit
  setAllDone(found.node, !cur)

  if (!cur) {
    ElMessage.success(`已点亮「${found.node.title}」`)
    if (found.depth === 1 && found.node.badgeName) {
      ElMessage.success(`获得分支徽章「${found.node.badgeName}」`)
    } else if (found.parent?.badgeName && !beforeBranchLit && nodeStats(found.parent).lit) {
      ElMessage.success(`完成整个分支，获得徽章「${found.parent.badgeName}」`)
    }
    if (!beforeRootLit && nodeStats(currentMap.value.root).lit) {
      trophyModal.icon = currentMap.value.grandBadge?.icon || '🏆'
      trophyModal.title = `解锁「${currentMap.value.grandBadge?.title || currentMap.value.name}」`
      trophyModal.desc = `恭喜你点亮了「${currentMap.value.name}」整张脑图的全部技能节点！`
      trophyModal.open = true
    }
  } else {
    ElMessage.info(`已取消点亮「${found.node.title}」`)
  }
  void persistCurrentMap()
}

function onNodeFieldChange(
  key: 'title' | 'icon' | 'color' | 'bgColor' | 'badgeName' | 'badgeIcon' | 'badgeDesc' | 'rarity' | 'note',
  val: string,
) {
  if (!isOwner.value || !selectedInfo.value || !currentMap.value) return
  selectedInfo.value.node[key] = val
  if (selectedInfo.value.depth === 0 && key === 'title') currentMap.value.name = val
  if (selectedInfo.value.depth === 0 && key === 'icon') currentMap.value.icon = val
  debouncedPersist()
}

function onGrandBadgeChange(key: 'title' | 'icon' | 'rarity' | 'desc', val: string) {
  if (!isOwner.value || !currentMap.value) return
  currentMap.value.grandBadge = { ...currentMap.value.grandBadge, [key]: val }
  debouncedPersist()
}

function toggleTask(idx: number) {
  if (!isOwner.value || !selectedInfo.value) return
  const tasks = selectedInfo.value.node.tasks
  if (!tasks || !tasks[idx]) return
  tasks[idx].done = !tasks[idx].done
  if (tasks.length && tasks.every((t) => t.done)) {
    selectedInfo.value.node.done = true
    selectedInfo.value.node.completedAt = selectedInfo.value.node.completedAt || new Date().toISOString().slice(0, 10)
  }
  void persistCurrentMap()
}

function addTask() {
  if (!isOwner.value || !selectedInfo.value) return
  const text = newTaskText.value.trim()
  if (!text) return
  if (!selectedInfo.value.node.tasks) selectedInfo.value.node.tasks = []
  selectedInfo.value.node.tasks.push({ text, done: false })
  newTaskText.value = ''
  void persistCurrentMap()
}

function deleteTask(idx: number) {
  if (!isOwner.value || !selectedInfo.value?.node.tasks) return
  selectedInfo.value.node.tasks.splice(idx, 1)
  void persistCurrentMap()
}

function removeCurrentNode() {
  if (!isOwner.value || !selectedInfo.value?.parent) return
  const { node, parent } = selectedInfo.value
  ElMessageBox.confirm(`确定删除节点「${node.title}」及其子节点吗？`, '删除确认', { type: 'warning' })
    .then(() => {
      parent.children = (parent.children || []).filter((c) => c.id !== node.id)
      closeDrawer()
      void persistCurrentMap()
      ElMessage.success('已删除节点')
    })
    .catch(() => {})
}

/* ========= 新建 / 删除目标 ========= */
function openNewGoalDialog() {
  newGoal.name = ''
  newGoal.icon = '🎯'
  newGoal.accent = '#2563eb'
  newGoal.badgeTitle = ''
  newGoal.badgeIcon = '🏆'
  newGoal.badgeDesc = ''
  goalDialogOpen.value = true
}

async function submitNewGoal() {
  const name = newGoal.name.trim()
  if (!name) {
    ElMessage.warning('请输入目标名称')
    return
  }
  const id = `map-${Date.now()}`
  const payload: CareerMap = {
    id,
    name,
    icon: newGoal.icon.trim() || '🎯',
    accent: newGoal.accent || '#2563eb',
    sortOrder: maps.value.length + 1,
    grandBadge: {
      title: newGoal.badgeTitle.trim() || `${name}大勋章`,
      icon: newGoal.badgeIcon.trim() || '🏆',
      rarity: 'legend',
      desc: newGoal.badgeDesc.trim() || `点亮「${name}」脑图全部节点获得`,
    },
    root: {
      id: `${id}-root`,
      title: name,
      icon: newGoal.icon.trim() || '🎯',
      children: [
        {
          id: `${id}-b1`,
          title: '起步阶段',
          icon: '🌱',
          color: newGoal.accent || '#2563eb',
          badgeName: '启程者',
          badgeIcon: '🥉',
          badgeDesc: '迈出第一步，完成起步阶段全部内容。',
          rarity: 'bronze',
          children: [
            {
              id: `${id}-l1`,
              title: '梳理学习清单',
              done: false,
              tasks: [{ text: '收集 3 份学习资料', done: false }],
            },
          ],
        },
      ],
    },
  }
  try {
    const created = await createCareerMap(payload)
    maps.value.push(created)
    currentMapId.value = created.id
    goalDialogOpen.value = false
    ElMessage.success(`已创建目标「${name}」`)
    nextTick(() => fitView())
  } catch (err: any) {
    ElMessage.error(err?.message || '创建失败')
  }
}

function removeCurrentGoal() {
  const m = currentMap.value
  if (!m || !isOwner.value) return
  if (maps.value.length <= 1) {
    ElMessage.warning('至少保留一个目标')
    return
  }
  ElMessageBox.confirm(`确定删除整个目标脑图「${m.name}」吗？`, '删除确认', { type: 'warning' })
    .then(async () => {
      await deleteCareerMap(m.id)
      maps.value = maps.value.filter((x) => x.id !== m.id)
      currentMapId.value = maps.value[0]?.id || ''
      closeDrawer()
      ElMessage.success('已删除目标')
      nextTick(() => fitView())
    })
    .catch(() => {})
}

function onResize() {
  fitView()
}

function getNodeInlineStyle(it: PlacedNode): Record<string, string> {
  const style: Record<string, string> = {
    left: (it.depth === 0 ? it.x : it.side === 'right' ? it.x : it.x - it.width) + 'px',
    top: it.y + 'px',
    '--bcolor': it.color,
  }
  if (it.depth > 0) {
    style.width = it.width + 'px'
    if (it.node.bgColor && !nodeStats(it.node).lit) {
      style.background = it.node.bgColor
    }
  }
  return style
}

onMounted(() => {
  void initData()
  window.addEventListener('mousemove', onWindowMouseMove)
  window.addEventListener('mouseup', onWindowMouseUp)
  window.addEventListener('resize', onResize)
})

onBeforeUnmount(() => {
  if (saveTimer) window.clearTimeout(saveTimer)
  window.removeEventListener('mousemove', onWindowMouseMove)
  window.removeEventListener('mouseup', onWindowMouseUp)
  window.removeEventListener('resize', onResize)
})
</script>

<template>
  <div class="section cp-page">
    <div class="cp-container">
      <!-- 紧凑页头 -->
      <header class="cp-hero">
        <p class="cp-eyebrow">ROADMAP &amp; SKILL TREE</p>
        <h1 class="cp-title">规<em>划</em></h1>
        <span class="cp-title-line" />
        <p class="cp-sub">把长期目标拆解为可点亮的脑图分支，每完成一步都值得一枚勋章。</p>
      </header>

      <!-- 顶部目标切换与统计 -->
      <div class="top-bar">
        <div class="tree-pills">
          <button
            v-for="m in maps"
            :key="m.id"
            type="button"
            class="tree-pill"
            :class="{ active: currentMap?.id === m.id }"
            :style="{ '--pill-color': m.accent || '#2563eb' } as any"
            @click="selectMap(m.id)"
          >
            <span>{{ m.icon || '🎯' }}</span>
            <span>{{ m.name }}</span>
            <span class="pill-pct">
              {{ nodeStats(m.root).total ? Math.round((nodeStats(m.root).done / nodeStats(m.root).total) * 100) : 0 }}%
            </span>
          </button>
          <button v-if="isOwner" type="button" class="tree-pill add-pill" @click="openNewGoalDialog">
            + 新建目标
          </button>
        </div>

        <div class="mini-stats">
          <span class="role-badge" :class="{ owner: isOwner }">
            {{ isOwner ? (saving ? '保存中…' : '站长模式') : '只读展示' }}
          </span>
          <span>已点亮<strong>{{ totalStats.done }}/{{ totalStats.total }}</strong></span>
          <span>已获徽章<strong class="gold">{{ totalStats.badges }}</strong></span>
        </div>
      </div>

      <el-skeleton v-if="loading" :rows="8" animated class="cp-skeleton" />
      <el-empty v-else-if="!currentMap" description="暂无职业规划脑图">
        <el-button v-if="isOwner" type="primary" @click="openNewGoalDialog">创建第一个目标</el-button>
      </el-empty>

      <!-- 宽屏双栏主工作区：左侧徽章柜 + 右侧逻辑图/脑图画布 -->
      <div v-else class="cp-workspace">
        <!-- 左侧徽章与成就栏 -->
        <aside class="badge-sidebar">
          <div class="bs-head">
            <h3>🏆 徽章成就</h3>
            <span class="bs-count">{{ unlockedBadgeCount }} / {{ currentBadges.length }}</span>
          </div>

          <div class="bs-list">
            <button
              v-for="(b, idx) in currentBadges"
              :key="idx"
              type="button"
              class="badge-card"
              :class="[`rarity-${b.rarity}`, { unlocked: b.unlocked }]"
              @click="openBadgeShowcase(b)"
            >
              <div class="badge-medal">
                <img v-if="isImageUrl(b.icon)" :src="b.icon" :alt="b.title" class="badge-img" />
                <span v-else>{{ b.icon }}</span>
              </div>
              <div class="badge-body">
                <div class="badge-title-row">
                  <strong>{{ b.title }}</strong>
                  <span class="rarity-pill" :class="`r-${b.rarity}`">{{ b.rarityLabel }}</span>
                </div>
                <p>{{ b.condition }}</p>
                <div class="badge-prog-row">
                  <div class="badge-prog-track">
                    <div
                      class="badge-prog-fill"
                      :class="{ done: b.unlocked }"
                      :style="{ width: (b.total ? Math.round((b.done / b.total) * 100) : 0) + '%' }"
                    />
                  </div>
                  <span class="badge-state">{{ b.unlocked ? '已获得' : `${b.done}/${b.total}` }}</span>
                </div>
              </div>
            </button>
          </div>
          <p class="bs-tip">点击任意徽章卡片查看详情与动效</p>
        </aside>

        <!-- 右侧脑图画布 -->
        <div
          ref="shellRef"
          class="mindmap-shell"
          @mousedown="onCanvasMouseDown"
          @wheel="onCanvasWheel"
        >
          <div class="canvas-title-badge" @click="openBadgeShowcase(currentBadges[0])">
            <div class="ctb-trophy" :class="{ unlocked: nodeStats(currentMap.root).lit }">
              <img
                v-if="isImageUrl(currentMap.grandBadge?.icon)"
                :src="currentMap.grandBadge?.icon"
                alt="大勋章"
                class="badge-img"
              />
              <span v-else>{{ currentMap.grandBadge?.icon || '🏆' }}</span>
            </div>
            <div class="ctb-info">
              <strong>{{ currentMap.grandBadge?.title || `${currentMap.name}大勋章` }}</strong>
              <small v-if="nodeStats(currentMap.root).lit">🎉 已全部点亮，达成成就！</small>
              <small v-else>
                进度 {{ nodeStats(currentMap.root).done }}/{{ nodeStats(currentMap.root).total }}
                ({{ nodeStats(currentMap.root).total ? Math.round((nodeStats(currentMap.root).done / nodeStats(currentMap.root).total) * 100) : 0 }}%)
              </small>
            </div>
          </div>

          <div class="canvas-tools" @mousedown.stop>
            <button type="button" class="tool-btn" :class="{ on: layoutMode === 'logic' }" @click="setLayout('logic')">
              → 逻辑图
            </button>
            <button type="button" class="tool-btn" :class="{ on: layoutMode === 'mindmap' }" @click="setLayout('mindmap')">
              ⇄ 左右脑图
            </button>
            <span class="tool-sep" />
            <button type="button" class="tool-btn" @click="expandAll(true)">全部展开</button>
            <button type="button" class="tool-btn" @click="expandAll(false)">收起二级</button>
            <span class="tool-sep" />
            <button type="button" class="tool-btn" @click="zoomBy(-0.12)">−</button>
            <span class="zoom-label">{{ Math.round(view.scale * 100) }}%</span>
            <button type="button" class="tool-btn" @click="zoomBy(0.12)">+</button>
            <button type="button" class="tool-btn" @click="fitView">⌖ 居中</button>
          </div>

          <div
            class="mm-viewport"
            :style="{ transform: `translate(${view.x}px, ${view.y}px) scale(${view.scale})` }"
          >
            <svg class="mm-svg">
              <path
                v-for="(edge, idx) in layoutData.edges"
                :key="idx"
                :d="edge.d"
                :stroke="edge.color"
                :stroke-width="edge.strokeWidth"
                class="mm-branch"
                :class="{ lit: edge.lit, dim: edge.dim }"
                :opacity="edge.lit ? 1 : 0.62"
              />
            </svg>

            <div ref="nodesRef" class="mm-nodes">
              <div
                v-for="it in layoutData.nodes"
                :key="it.node.id"
                class="mm-node"
                :class="[
                  `depth-${Math.min(it.depth, 3)}`,
                  {
                    lit: nodeStats(it.node).lit,
                    completed: it.depth === 0 && nodeStats(it.node).lit,
                    readonly: !isOwner,
                    selected: selectedNodeId === it.node.id,
                  },
                ]"
                :style="getNodeInlineStyle(it)"
                @click="openNode(it.node.id)"
              >
                <span
                  v-if="it.depth > 0"
                  class="mm-check"
                  :title="isOwner ? '点击快速点亮/取消' : nodeStats(it.node).lit ? '已点亮' : '未完成'"
                  @click.stop="isOwner && quickToggleLit(it.node.id)"
                >
                  ✓
                </span>
                <span v-else>{{ it.node.icon || '🎯' }}</span>

                <span class="mm-label">
                  <template v-if="it.depth === 0">
                    {{ it.node.title }}
                    <span class="mm-root-sub">{{ nodeStats(it.node).done }} / {{ nodeStats(it.node).total }} 已点亮</span>
                    <span class="mm-root-bar">
                      <span
                        class="mm-root-bar-fill"
                        :style="{
                          width: (nodeStats(it.node).total ? Math.round((nodeStats(it.node).done / nodeStats(it.node).total) * 100) : 0) + '%',
                        }"
                      />
                    </span>
                  </template>
                  <template v-else>
                    {{ it.depth === 1 && it.node.icon ? it.node.icon + ' ' : '' }}{{ it.node.title }}
                  </template>
                </span>

                <span v-if="it.depth > 0 && it.node.children?.length" class="mm-progress-tag">
                  {{ nodeStats(it.node).done }}/{{ nodeStats(it.node).total }}
                </span>
                <span v-if="it.node.badgeName" class="mm-badge-star" :title="`徽章：${it.node.badgeName}`">
                  <img v-if="isImageUrl(it.node.badgeIcon)" :src="it.node.badgeIcon" class="mini-badge-img" alt="" />
                  <template v-else>{{ it.node.badgeIcon || '🏅' }}</template>
                </span>

                <!-- 折叠按钮 -->
                <button
                  v-if="it.depth > 0 && it.node.children?.length"
                  type="button"
                  class="mm-toggle"
                  :class="{ collapsed: it.node.collapsed }"
                  :style="{ [it.side === 'right' ? 'right' : 'left']: '-10px', '--bcolor': it.color } as any"
                  @click.stop="toggleCollapse(it.node)"
                >
                  {{ it.node.collapsed ? countHiddenDescendants(it.node) : '−' }}
                </button>

                <!-- 站长模式：画布直接点击「+」新建子节点 -->
                <button
                  v-if="isOwner"
                  type="button"
                  class="mm-add-btn"
                  :class="[
                    it.depth === 0 ? 'on-root' : it.side === 'left' ? 'on-left' : 'on-right',
                    { shifted: it.depth > 0 && Boolean(it.node.children?.length) },
                  ]"
                  title="新增子节点"
                  @click.stop="quickAddChildOnCanvas(it.node, it.depth)"
                >
                  +
                </button>
              </div>
            </div>
          </div>

          <div class="canvas-hint">
            {{
              isOwner
                ? '站长模式 · 悬浮节点点「+」新增子节点 · 点圆圈快速点亮 · 点节点编辑样式/图标/徽章'
                : '拖拽空白处平移 · 滚轮缩放 · 点击节点查看进度与记录'
            }}
          </div>
        </div>
      </div>
    </div>

    <!-- 右侧节点详情与样式抽屉 -->
    <el-drawer
      v-model="drawerOpen"
      size="420px"
      :title="selectedInfo ? `${selectedInfo.node.icon ? selectedInfo.node.icon + ' ' : ''}${selectedInfo.node.title}` : '节点详情'"
      @close="selectedNodeId = null"
    >
      <template v-if="selectedInfo">
        <p class="drawer-path">{{ selectedInfo.path.join(' / ') }} · {{ selectedStats.done }}/{{ selectedStats.total }} 已点亮</p>

        <div class="d-sec">
          <span class="role-badge" :class="{ owner: isOwner }">
            {{ isOwner ? '站长模式 · 可编辑' : '游客只读 · 仅浏览' }}
          </span>
        </div>

        <!-- 站长模式：目标或节点完整样式与徽章编辑 -->
        <template v-if="isOwner">
          <div v-if="selectedInfo.depth === 0 && currentMap" class="d-sec">
            <h4>目标信息与图标</h4>
            <el-input
              :model-value="selectedInfo.node.title"
              placeholder="目标名称"
              @update:model-value="(v: string) => onNodeFieldChange('title', v)"
            />
            <div class="icon-picker">
              <button
                v-for="ic in NODE_ICONS"
                :key="ic"
                type="button"
                class="ic-opt"
                :class="{ active: selectedInfo.node.icon === ic }"
                @click="onNodeFieldChange('icon', ic)"
              >
                {{ ic }}
              </button>
            </div>
          </div>

          <div v-if="selectedInfo.depth === 0 && currentMap" class="d-sec badge-cfg-box">
            <h4>🏆 终极大勋章配置</h4>
            <div class="d-row-2">
              <el-input
                :model-value="currentMap.grandBadge?.title || ''"
                placeholder="终极大勋章名称"
                @update:model-value="(v: string) => onGrandBadgeChange('title', v)"
              />
              <el-select
                :model-value="currentMap.grandBadge?.rarity || 'legend'"
                @update:model-value="(v: string) => onGrandBadgeChange('rarity', v)"
              >
                <el-option value="legend" label="传奇" />
                <el-option value="gold" label="黄金" />
                <el-option value="silver" label="白银" />
                <el-option value="bronze" label="青铜" />
              </el-select>
            </div>

            <div class="upload-badge-row">
              <div class="badge-preview-mini">
                <img v-if="isImageUrl(currentMap.grandBadge?.icon)" :src="currentMap.grandBadge?.icon" class="badge-img" alt="" />
                <span v-else>{{ currentMap.grandBadge?.icon || '🏆' }}</span>
              </div>
              <label class="upload-btn">
                <input type="file" accept="image/png,image/svg+xml,image/webp,image/jpeg,image/gif" hidden @change="onUploadGrandBadge" />
                {{ grandBadgeUploading ? '上传中…' : '上传徽章图标 (PNG/SVG)' }}
              </label>
            </div>

            <div class="icon-picker compact">
              <button
                v-for="bi in BADGE_ICONS"
                :key="bi"
                type="button"
                class="ic-opt"
                :class="{ active: currentMap.grandBadge?.icon === bi }"
                @click="onGrandBadgeChange('icon', bi)"
              >
                {{ bi }}
              </button>
            </div>

            <el-input
              type="textarea"
              :rows="2"
              style="margin-top: 8px"
              :model-value="currentMap.grandBadge?.desc || ''"
              placeholder="徽章获得介绍（点击徽章弹窗展示）"
              @update:model-value="(v: string) => onGrandBadgeChange('desc', v)"
            />
          </div>

          <template v-if="selectedInfo.depth > 0">
            <div class="d-sec">
              <h4>节点名称与图标</h4>
              <el-input
                :model-value="selectedInfo.node.title"
                placeholder="节点名称"
                @update:model-value="(v: string) => onNodeFieldChange('title', v)"
              />
              <div class="icon-picker">
                <button
                  v-for="ic in NODE_ICONS"
                  :key="ic"
                  type="button"
                  class="ic-opt"
                  :class="{ active: selectedInfo.node.icon === ic }"
                  @click="onNodeFieldChange('icon', ic)"
                >
                  {{ ic }}
                </button>
              </div>
            </div>

            <div class="d-sec">
              <h4>节点颜色与背景样式</h4>
              <template v-if="selectedInfo.depth === 1">
                <div class="swatch-label">分支主色（线条与边框）</div>
                <div class="swatch-row">
                  <button
                    v-for="c in BRANCH_COLORS"
                    :key="c"
                    type="button"
                    class="swatch-dot"
                    :class="{ active: (selectedInfo.node.color || selectedInfo.color) === c }"
                    :style="{ background: c }"
                    @click="onNodeFieldChange('color', c)"
                  />
                  <input
                    type="color"
                    class="color-input"
                    :value="selectedInfo.node.color || selectedInfo.color"
                    @input="(e: any) => onNodeFieldChange('color', e.target.value)"
                  />
                </div>
              </template>

              <div class="swatch-label" style="margin-top: 10px">节点背景色（未点亮态）</div>
              <div class="swatch-row">
                <button
                  v-for="bg in BG_SWATCHES"
                  :key="bg"
                  type="button"
                  class="swatch-dot bg-dot"
                  :class="{ active: (selectedInfo.node.bgColor || '#ffffff') === bg }"
                  :style="{ background: bg }"
                  @click="onNodeFieldChange('bgColor', bg)"
                />
                <input
                  type="color"
                  class="color-input"
                  :value="selectedInfo.node.bgColor || '#ffffff'"
                  @input="(e: any) => onNodeFieldChange('bgColor', e.target.value)"
                />
              </div>
            </div>

            <div v-if="selectedInfo.depth === 1" class="d-sec badge-cfg-box">
              <h4>🏅 分支徽章配置（可选）</h4>
              <div class="d-row-2">
                <el-input
                  :model-value="selectedInfo.node.badgeName || ''"
                  placeholder="徽章名称，如：基础筑基者"
                  @update:model-value="(v: string) => onNodeFieldChange('badgeName', v)"
                />
                <el-select
                  :model-value="selectedInfo.node.rarity || 'silver'"
                  @update:model-value="(v: string) => onNodeFieldChange('rarity', v)"
                >
                  <el-option value="bronze" label="青铜" />
                  <el-option value="silver" label="白银" />
                  <el-option value="gold" label="黄金" />
                  <el-option value="legend" label="传奇" />
                </el-select>
              </div>

              <div class="upload-badge-row">
                <div class="badge-preview-mini">
                  <img
                    v-if="isImageUrl(selectedInfo.node.badgeIcon)"
                    :src="selectedInfo.node.badgeIcon"
                    class="badge-img"
                    alt=""
                  />
                  <span v-else>{{ selectedInfo.node.badgeIcon || selectedInfo.node.icon || '🏅' }}</span>
                </div>
                <label class="upload-btn">
                  <input type="file" accept="image/png,image/svg+xml,image/webp,image/jpeg,image/gif" hidden @change="onUploadBranchBadge" />
                  {{ badgeUploading ? '上传中…' : '上传徽章图标 (PNG/SVG)' }}
                </label>
              </div>

              <div class="icon-picker compact">
                <button
                  v-for="bi in BADGE_ICONS"
                  :key="bi"
                  type="button"
                  class="ic-opt"
                  :class="{ active: selectedInfo.node.badgeIcon === bi }"
                  @click="onNodeFieldChange('badgeIcon', bi)"
                >
                  {{ bi }}
                </button>
              </div>

              <el-input
                type="textarea"
                :rows="2"
                style="margin-top: 8px"
                :model-value="selectedInfo.node.badgeDesc || ''"
                placeholder="徽章获得介绍（点击徽章弹窗展示）"
                @update:model-value="(v: string) => onNodeFieldChange('badgeDesc', v)"
              />
            </div>
          </template>
        </template>

        <!-- 游客只读：说明与徽章 -->
        <template v-else>
          <div class="d-sec">
            <h4>说明</h4>
            <p class="d-desc">{{ selectedInfo.node.desc || '拆解具体子任务，全部完成后点亮即可获得对应徽章。' }}</p>
          </div>
          <div v-if="selectedInfo.node.badgeName" class="d-sec">
            <h4>完成奖励徽章</h4>
            <p class="d-desc">
              <strong>{{ selectedInfo.node.badgeName }}</strong>（{{ selectedStats.lit ? '已解锁' : '点亮该分支全部子节点解锁' }}）
            </p>
          </div>
        </template>

        <!-- 叶节点任务清单 -->
        <div v-if="selectedIsLeaf" class="d-sec">
          <h4>学习任务清单</h4>
          <div class="check-list">
            <template v-if="isOwner">
              <div v-for="(t, i) in selectedInfo.node.tasks || []" :key="i" class="d-task-row">
                <label class="check-item" :class="{ checked: t.done }">
                  <input type="checkbox" :checked="t.done" @change="toggleTask(i)" />
                  <span>{{ t.text }}</span>
                </label>
                <button type="button" class="d-task-del" @click="deleteTask(i)">×</button>
              </div>
              <div class="d-add-row">
                <el-input v-model="newTaskText" placeholder="新增一条子任务，回车添加" @keyup.enter="addTask" />
                <el-button type="primary" @click="addTask">添加</el-button>
              </div>
            </template>
            <template v-else>
              <div v-for="(t, i) in selectedInfo.node.tasks || []" :key="i" class="check-item readonly" :class="{ checked: t.done }">
                <span class="ro-check">{{ t.done ? '✓' : '' }}</span>
                <span>{{ t.text }}</span>
              </div>
              <p v-if="!selectedInfo.node.tasks?.length" class="d-desc muted">暂未添加子任务</p>
            </template>
          </div>
        </div>

        <!-- 心得/完成记录（L1） -->
        <div v-if="isOwner && selectedIsLeaf" class="d-sec">
          <h4>完成心得 / 备注（可选）</h4>
          <el-input
            type="textarea"
            :rows="3"
            :model-value="selectedInfo.node.note || ''"
            placeholder="记录一点学习收获或完成小结…"
            @update:model-value="(v: string) => onNodeFieldChange('note', v)"
          />
        </div>
        <div v-else-if="!isOwner && (selectedInfo.node.note || selectedInfo.node.completedAt)" class="d-sec">
          <h4>站长完成记录</h4>
          <div class="note-box">
            <div>{{ selectedInfo.node.note || '已按计划完成该技能节点。' }}</div>
            <div v-if="selectedInfo.node.completedAt" class="note-date">点亮日期：{{ selectedInfo.node.completedAt }}</div>
          </div>
        </div>
      </template>

      <template #footer>
        <div v-if="selectedInfo && isOwner" class="drawer-footer">
          <template v-if="selectedInfo.depth === 0">
            <el-button type="danger" plain @click="removeCurrentGoal">删除目标</el-button>
            <el-button type="primary" @click="closeDrawer">完成</el-button>
          </template>
          <template v-else>
            <el-button type="danger" plain @click="removeCurrentNode">删除节点</el-button>
            <el-button :type="selectedStats.lit ? 'warning' : 'primary'" @click="quickToggleLit(selectedInfo.node.id)">
              {{ selectedStats.lit ? '取消点亮' : selectedIsLeaf ? '✨ 点亮此技能' : '✨ 全部点亮此分支' }}
            </el-button>
          </template>
        </div>
        <el-button v-else style="width: 100%" @click="closeDrawer">关闭</el-button>
      </template>
    </el-drawer>

    <!-- 徽章动效展示弹窗 -->
    <el-dialog v-model="badgeModalOpen" width="400px" align-center class="badge-showcase-dialog">
      <div v-if="activeBadge" class="bs-modal" :class="[`rarity-${activeBadge.rarity}`, { unlocked: activeBadge.unlocked }]">
        <div class="bs-stage">
          <div v-if="activeBadge.unlocked" class="bs-rays" />
          <div v-if="activeBadge.unlocked" class="bs-ring" />
          <div class="bs-medal-lg">
            <img v-if="isImageUrl(activeBadge.icon)" :src="activeBadge.icon" :alt="activeBadge.title" class="badge-img" />
            <span v-else>{{ activeBadge.icon }}</span>
          </div>
        </div>

        <span class="rarity-pill lg" :class="`r-${activeBadge.rarity}`">{{ activeBadge.rarityLabel }}成就</span>
        <h3>{{ activeBadge.title }}</h3>
        <p class="bs-desc">{{ activeBadge.desc }}</p>

        <div class="bs-meta-card">
          <span>{{ activeBadge.condition }}</span>
          <strong :class="{ ok: activeBadge.unlocked }">
            {{ activeBadge.unlocked ? '✨ 已解锁获得' : `${activeBadge.done} / ${activeBadge.total}` }}
          </strong>
        </div>

        <div class="badge-prog-track lg">
          <div
            class="badge-prog-fill"
            :class="{ done: activeBadge.unlocked }"
            :style="{ width: (activeBadge.total ? Math.round((activeBadge.done / activeBadge.total) * 100) : 0) + '%' }"
          />
        </div>
      </div>
    </el-dialog>

    <!-- 新建目标弹窗 -->
    <el-dialog v-model="goalDialogOpen" title="🎯 创建新目标脑图" width="440px" align-center>
      <el-form label-position="top">
        <div class="d-row-2">
          <el-form-item label="目标名称">
            <el-input v-model="newGoal.name" placeholder="例如：AI 应用开发" />
          </el-form-item>
          <el-form-item label="图标">
            <el-input v-model="newGoal.icon" />
          </el-form-item>
        </div>
        <el-form-item label="主题色">
          <el-select v-model="newGoal.accent" style="width: 100%">
            <el-option value="#2563eb" label="科技蓝" />
            <el-option value="#059669" label="成长绿" />
            <el-option value="#d97706" label="琥珀金" />
            <el-option value="#7c3aed" label="探索紫" />
            <el-option value="#e11d48" label="活力红" />
          </el-select>
        </el-form-item>
        <div class="d-row-2">
          <el-form-item label="终极大勋章名称">
            <el-input v-model="newGoal.badgeTitle" placeholder="例如：AI 工程师大勋章" />
          </el-form-item>
          <el-form-item label="勋章图标">
            <el-input v-model="newGoal.badgeIcon" />
          </el-form-item>
        </div>
        <el-form-item label="终极大勋章介绍">
          <el-input v-model="newGoal.badgeDesc" type="textarea" :rows="2" placeholder="点亮全部节点后展示的成就介绍" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="goalDialogOpen = false">取消</el-button>
        <el-button type="primary" @click="submitNewGoal">创建并打开</el-button>
      </template>
    </el-dialog>

    <!-- 终极大勋章庆祝弹窗 -->
    <el-dialog v-model="trophyModal.open" width="380px" align-center :show-close="false">
      <div class="trophy-celebrate">
        <div class="trophy-halo">
          <img v-if="isImageUrl(trophyModal.icon)" :src="trophyModal.icon" class="badge-img" alt="" />
          <span v-else>{{ trophyModal.icon }}</span>
        </div>
        <h3>{{ trophyModal.title }}</h3>
        <p>{{ trophyModal.desc }}</p>
        <el-button type="warning" size="large" style="width: 100%" @click="trophyModal.open = false">
          太棒了，继续点亮下一个目标！
        </el-button>
      </div>
    </el-dialog>
  </div>
</template>

<style scoped>
.cp-page {
  padding-top: 10px;
  padding-bottom: 12px;
  position: relative;
}
.cp-container {
  max-width: 1860px;
  width: 100%;
  margin: 0 auto;
  padding: 0 24px;
}

/* 紧凑页头（科技蓝主题，一屏完整呈现） */
.cp-hero {
  text-align: center;
  padding: 0 0 8px;
  display: flex;
  flex-direction: column;
  align-items: center;
}
.cp-eyebrow {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  margin: 0 0 2px;
  font-family: Consolas, monospace;
  font-size: 9.5px;
  letter-spacing: 0.22em;
  color: #94a3b8;
}
.cp-eyebrow::before,
.cp-eyebrow::after {
  content: '';
  width: 18px;
  height: 1px;
  background: #cbd5e1;
}
.cp-title {
  margin: 0;
  font-size: 24px;
  line-height: 1.15;
  letter-spacing: 0.08em;
  color: #0f172a;
}
.cp-title em {
  font-style: normal;
  background: linear-gradient(135deg, #2563eb 0%, #4f46e5 100%);
  -webkit-background-clip: text;
  background-clip: text;
  color: transparent;
}
.cp-title-line {
  display: block;
  width: 48px;
  height: 2.5px;
  margin: 5px auto 0;
  border-radius: 2px;
  background: linear-gradient(90deg, #2563eb, #6366f1);
}
.cp-sub {
  margin: 4px 0 0;
  font-size: 12px;
  color: #64748b;
}
.cp-skeleton {
  background: #fff;
  padding: 28px;
  border-radius: 16px;
  border: 1px solid var(--border);
}

.top-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 10px;
  margin-bottom: 10px;
}
.tree-pills {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
}
.tree-pill {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 7px 14px;
  background: #fff;
  border: 1.5px solid var(--border);
  border-radius: 999px;
  cursor: pointer;
  font-family: inherit;
  font-size: 13px;
  color: var(--text-main);
  transition: all 0.2s;
  box-shadow: 0 2px 10px rgba(15, 23, 42, 0.04);
}
.tree-pill:hover {
  border-color: #93c5fd;
  transform: translateY(-1px);
}
.tree-pill.active {
  border-color: var(--pill-color, var(--primary));
  background: color-mix(in srgb, var(--pill-color, var(--primary)) 8%, #fff);
  font-weight: 600;
}
.tree-pill.add-pill {
  border-style: dashed;
  border-color: #93c5fd;
  color: var(--primary);
  background: #f8fbff;
  font-weight: 600;
}
.pill-pct {
  font-size: 11px;
  padding: 1px 7px;
  border-radius: 999px;
  background: #f1f5f9;
  color: var(--text-sub);
  font-weight: 600;
}
.tree-pill.active .pill-pct {
  background: var(--pill-color, var(--primary));
  color: #fff;
}

.mini-stats {
  display: flex;
  align-items: center;
  gap: 14px;
  background: #fff;
  border: 1px solid var(--border);
  border-radius: 999px;
  padding: 6px 14px;
  font-size: 12.5px;
  color: var(--text-sub);
  box-shadow: 0 2px 10px rgba(15, 23, 42, 0.04);
}
.mini-stats strong {
  color: var(--text-main);
  font-family: Georgia, serif;
  font-size: 14px;
  margin-left: 3px;
}
.mini-stats .gold {
  color: #d97706;
}
.role-badge {
  font-size: 11px;
  font-weight: 600;
  padding: 2px 8px;
  border-radius: 999px;
  background: #f1f5f9;
  color: #64748b;
}
.role-badge.owner {
  background: #eff6ff;
  color: var(--primary);
}

/* 宽屏双栏工作区（加宽两侧利用、增强层次感、一屏适配） */
.cp-workspace {
  display: grid;
  grid-template-columns: 336px 1fr;
  gap: 14px;
  align-items: stretch;
}

/* 左侧徽章栏 */
.badge-sidebar {
  background: linear-gradient(180deg, #ffffff 0%, #f8fafc 100%);
  border: 1px solid #d7e0ec;
  border-radius: 18px;
  padding: 14px 14px 10px;
  box-shadow:
    0 12px 30px rgba(15, 23, 42, 0.08),
    0 2px 6px rgba(15, 23, 42, 0.04),
    inset 0 1px 0 rgba(255, 255, 255, 0.95);
  display: flex;
  flex-direction: column;
  height: calc(100vh - 280px);
  min-height: 430px;
}
.bs-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 10px;
  padding-bottom: 9px;
  border-bottom: 1px solid #e6ecf5;
}
.bs-head h3 {
  margin: 0;
  font-size: 14.5px;
  color: #0f172a;
}
.bs-count {
  font-size: 11.5px;
  font-weight: 700;
  color: var(--primary);
  background: #eff6ff;
  padding: 2px 9px;
  border-radius: 999px;
  border: 1px solid #dbeafe;
}
.bs-list {
  display: flex;
  flex-direction: column;
  gap: 9px;
  overflow-y: auto;
  flex: 1;
  padding-right: 2px;
}
.bs-tip {
  margin: 8px 0 0;
  font-size: 11px;
  color: #94a3b8;
  text-align: center;
}

.badge-card {
  width: 100%;
  text-align: left;
  font-family: inherit;
  background: #ffffff;
  border: 1px solid #dfe6f1;
  border-radius: 13px;
  padding: 10px 12px;
  display: flex;
  align-items: center;
  gap: 11px;
  cursor: pointer;
  box-shadow: 0 2px 8px rgba(15, 23, 42, 0.04);
  transition: transform 0.2s ease, box-shadow 0.2s ease, border-color 0.2s ease;
}
.badge-card:hover {
  transform: translateY(-2px);
  box-shadow: 0 8px 18px rgba(15, 23, 42, 0.07);
  border-color: #cbd5e1;
}
.badge-card.unlocked {
  border-color: #fcd34d;
  background: linear-gradient(135deg, #fffdf4 0%, #ffffff 74%);
  box-shadow: 0 6px 16px rgba(245, 158, 11, 0.12);
}
.badge-medal {
  width: 44px;
  height: 44px;
  border-radius: 12px;
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 21px;
  background: #f1f5f9;
  filter: grayscale(1);
  opacity: 0.45;
  border: 1.5px solid #e2e8f0;
  overflow: hidden;
}
.badge-img {
  width: 100%;
  height: 100%;
  object-fit: contain;
  padding: 4px;
}
.mini-badge-img {
  width: 14px;
  height: 14px;
  object-fit: contain;
  vertical-align: middle;
}
.badge-card.unlocked .badge-medal {
  filter: none;
  opacity: 1;
}
.rarity-bronze .badge-medal {
  background: linear-gradient(135deg, #fff7ed, #ffedd5);
  border-color: #fdba74;
}
.rarity-silver .badge-medal {
  background: linear-gradient(135deg, #f8fafc, #e2e8f0);
  border-color: #94a3b8;
}
.rarity-gold .badge-medal {
  background: linear-gradient(135deg, #fef3c7, #fbbf24);
  border-color: #f59e0b;
}
.rarity-legend .badge-medal {
  background: linear-gradient(135deg, #ede9fe, #c4b5fd, #fde68a);
  border-color: #8b5cf6;
}
.badge-body {
  min-width: 0;
  flex: 1;
}
.badge-title-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 6px;
  margin-bottom: 2px;
}
.badge-body strong {
  display: block;
  font-size: 13px;
  color: var(--text-main);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.rarity-pill {
  flex-shrink: 0;
  font-size: 10px;
  font-weight: 600;
  padding: 1px 6px;
  border-radius: 999px;
}
.rarity-pill.lg {
  font-size: 11px;
  padding: 3px 10px;
  display: inline-block;
  margin-bottom: 8px;
}
.rarity-pill.r-bronze { background: #fff7ed; color: #c2410c; }
.rarity-pill.r-silver { background: #f1f5f9; color: #475569; }
.rarity-pill.r-gold { background: #fef3c7; color: #b45309; }
.rarity-pill.r-legend { background: #f5f3ff; color: #6d28d9; }
.badge-body p {
  margin: 0 0 6px;
  font-size: 11px;
  color: var(--text-sub);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.badge-prog-row {
  display: flex;
  align-items: center;
  gap: 7px;
}
.badge-prog-track {
  flex: 1;
  height: 5px;
  border-radius: 999px;
  background: #edf1f7;
  overflow: hidden;
}
.badge-prog-track.lg {
  height: 7px;
  margin-top: 10px;
}
.badge-prog-fill {
  height: 100%;
  border-radius: 999px;
  background: linear-gradient(90deg, #60a5fa, #2563eb);
  transition: width 0.35s ease;
}
.badge-prog-fill.done {
  background: linear-gradient(90deg, #fbbf24, #d97706);
}
.badge-state {
  flex-shrink: 0;
  font-size: 10.5px;
  font-weight: 600;
  color: #94a3b8;
}
.badge-card.unlocked .badge-state {
  color: #059669;
}

/* 脑图画布 */
.mindmap-shell {
  position: relative;
  height: calc(100vh - 280px);
  min-height: 430px;
  background:
    radial-gradient(640px 280px at 88% 8%, rgba(59, 130, 246, 0.08), transparent 65%),
    radial-gradient(560px 260px at 10% 92%, rgba(99, 102, 241, 0.05), transparent 65%),
    radial-gradient(circle at 1px 1px, #d9e2ef 1px, transparent 0) 0 0 / 26px 26px,
    linear-gradient(180deg, #ffffff 0%, #f8fafd 100%);
  border: 1px solid #d7e0ec;
  border-radius: 18px;
  box-shadow:
    0 12px 32px rgba(15, 23, 42, 0.08),
    0 2px 6px rgba(15, 23, 42, 0.04),
    inset 0 1px 0 rgba(255, 255, 255, 0.95);
  overflow: hidden;
  user-select: none;
  cursor: grab;
}
.mindmap-shell.panning {
  cursor: grabbing;
}
.canvas-title-badge {
  position: absolute;
  top: 14px;
  left: 16px;
  z-index: 20;
  background: rgba(255, 255, 255, 0.92);
  backdrop-filter: blur(8px);
  border: 1px solid var(--border);
  border-radius: 12px;
  padding: 8px 13px;
  display: flex;
  align-items: center;
  gap: 10px;
  box-shadow: 0 4px 14px rgba(15, 23, 42, 0.06);
  cursor: pointer;
  transition: transform 0.2s;
}
.canvas-title-badge:hover {
  transform: translateY(-1px);
}
.ctb-trophy {
  width: 34px;
  height: 34px;
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 19px;
  background: #e2e8f0;
  filter: grayscale(1);
  opacity: 0.55;
  overflow: hidden;
}
.ctb-trophy.unlocked {
  background: linear-gradient(135deg, #fbbf24, #d97706);
  filter: none;
  opacity: 1;
}
.ctb-info strong {
  display: block;
  font-size: 13px;
}
.ctb-info small {
  font-size: 11px;
  color: var(--text-sub);
}
.canvas-tools {
  position: absolute;
  top: 14px;
  right: 16px;
  z-index: 20;
  display: flex;
  align-items: center;
  gap: 6px;
  background: rgba(255, 255, 255, 0.94);
  backdrop-filter: blur(8px);
  border: 1px solid var(--border);
  border-radius: 12px;
  padding: 5px;
  box-shadow: 0 4px 14px rgba(15, 23, 42, 0.06);
  cursor: default;
}
.tool-btn {
  border: none;
  background: transparent;
  color: #64748b;
  padding: 5px 10px;
  border-radius: 8px;
  font-size: 12px;
  font-family: inherit;
  cursor: pointer;
}
.tool-btn:hover { background: #f1f5f9; color: var(--text-main); }
.tool-btn.on { background: #eff6ff; color: var(--primary); font-weight: 600; }
.tool-sep { width: 1px; height: 18px; background: var(--border); }
.zoom-label { font-size: 11.5px; color: #64748b; min-width: 38px; text-align: center; }
.canvas-hint {
  position: absolute;
  bottom: 12px;
  left: 16px;
  z-index: 20;
  font-size: 11.5px;
  color: #94a3b8;
  background: rgba(255, 255, 255, 0.88);
  padding: 4px 10px;
  border-radius: 999px;
  border: 1px solid #edf0f5;
  pointer-events: none;
}

.mm-viewport {
  position: absolute;
  top: 0;
  left: 0;
  transform-origin: 0 0;
  will-change: transform;
}
.mm-svg {
  position: absolute;
  top: 0;
  left: 0;
  overflow: visible;
  pointer-events: none;
  z-index: 1;
}
.mm-nodes { position: relative; z-index: 2; }
.mm-branch { fill: none; stroke-linecap: round; transition: stroke 0.3s, opacity 0.3s; }
.mm-branch.dim { opacity: 0.4; stroke-dasharray: 5 4; }
.mm-branch.lit { opacity: 1; filter: drop-shadow(0 0 3px rgba(245, 158, 11, 0.28)); }

.mm-node {
  position: absolute;
  transform: translateY(-50%);
  display: inline-flex;
  align-items: center;
  gap: 7px;
  white-space: nowrap;
  cursor: pointer;
  transition: box-shadow 0.2s, border-color 0.2s, background 0.25s;
}
.mm-node.selected {
  outline: 3px solid rgba(37, 99, 235, 0.28);
  outline-offset: 2px;
  z-index: 11;
}
.mm-node.depth-0 {
  transform: translate(-50%, -50%);
  padding: 15px 24px 14px;
  border-radius: 20px;
  background: linear-gradient(135deg, #0f172a 0%, #1e3a8a 100%);
  color: #fff;
  font-size: 16.5px;
  font-weight: 700;
  box-shadow: 0 0 0 7px rgba(37, 99, 235, 0.08), 0 14px 32px rgba(15, 23, 42, 0.24);
  border: 2px solid rgba(255, 255, 255, 0.26);
}
.mm-node.depth-0.completed {
  background: linear-gradient(135deg, #d97706 0%, #f59e0b 60%, #fbbf24 100%);
  border-color: #fef3c7;
  box-shadow: 0 0 0 8px rgba(245, 158, 11, 0.16), 0 16px 36px rgba(217, 119, 6, 0.36);
}
.mm-root-sub { display: block; font-size: 11px; font-weight: 500; opacity: 0.85; margin-top: 2px; }
.mm-root-bar {
  display: block; width: 100%; height: 4px; margin-top: 6px;
  border-radius: 999px; background: rgba(255, 255, 255, 0.2); overflow: hidden;
}
.mm-root-bar-fill {
  display: block; height: 100%; border-radius: 999px;
  background: linear-gradient(90deg, #60a5fa, #fbbf24);
  transition: width 0.45s cubic-bezier(0.22, 1, 0.36, 1);
}
.mm-node.depth-1 {
  padding: 9px 14px;
  border-radius: 12px;
  background: #fff;
  border: 2px solid var(--bcolor, #2563eb);
  color: var(--text-main);
  font-size: 13.5px;
  font-weight: 700;
  box-shadow: 0 6px 16px rgba(15, 23, 42, 0.07);
}
.mm-node.depth-1.lit { background: var(--bcolor, #2563eb); color: #fff; }
.mm-node.depth-2, .mm-node.depth-3 {
  padding: 6px 12px;
  border-radius: 999px;
  background: #fff;
  border: 1.5px solid #cbd5e1;
  color: #334155;
  font-size: 12.5px;
  font-weight: 500;
  box-shadow: 0 3px 10px rgba(15, 23, 42, 0.04);
}
.mm-node.depth-2.lit, .mm-node.depth-3.lit {
  border-color: var(--bcolor, #2563eb);
  background: color-mix(in srgb, var(--bcolor, #2563eb) 11%, #fff);
  color: #0f172a;
  font-weight: 600;
}
.mm-label { white-space: nowrap; }
.mm-check {
  width: 18px; height: 18px; border-radius: 50%;
  border: 1.8px solid #cbd5e1; display: inline-flex; align-items: center; justify-content: center;
  font-size: 10px; flex-shrink: 0; color: transparent; background: #fff;
}
.mm-node.readonly .mm-check { cursor: default; }
.mm-node.lit .mm-check { background: var(--bcolor, #2563eb); border-color: var(--bcolor, #2563eb); color: #fff; }
.mm-node.depth-1.lit .mm-check { background: #fff; border-color: #fff; color: var(--bcolor, #2563eb); }
.mm-progress-tag {
  font-size: 10.5px; font-weight: 600; padding: 1px 6px;
  border-radius: 999px; background: #f1f5f9; color: #64748b;
}
.mm-node.depth-1.lit .mm-progress-tag { background: rgba(255, 255, 255, 0.26); color: #fff; }
.mm-badge-star { font-size: 12px; filter: grayscale(1); opacity: 0.35; display: inline-flex; align-items: center; }
.mm-node.lit .mm-badge-star { filter: none; opacity: 1; }
.mm-toggle {
  position: absolute; top: 50%; transform: translateY(-50%);
  width: 18px; height: 18px; border-radius: 50%;
  border: 1.5px solid #cbd5e1; background: #fff; color: #475569;
  font-size: 10.5px; font-weight: 700; display: flex; align-items: center; justify-content: center;
  cursor: pointer; z-index: 6; padding: 0;
}
.mm-toggle.collapsed { background: var(--bcolor, #2563eb); border-color: var(--bcolor, #2563eb); color: #fff; }

/* 画布节点直接新增「+」按钮（仅站长模式显示，悬浮高亮） */
.mm-add-btn {
  position: absolute;
  top: 50%;
  transform: translateY(-50%) scale(0.85);
  width: 22px;
  height: 22px;
  border-radius: 50%;
  border: 1.5px solid #fff;
  background: var(--bcolor, #2563eb);
  color: #fff;
  font-size: 14px;
  font-weight: 700;
  line-height: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  z-index: 12;
  padding: 0;
  opacity: 0;
  box-shadow: 0 3px 10px rgba(37, 99, 235, 0.32);
  transition: opacity 0.18s ease, transform 0.18s ease;
}
.mm-add-btn.on-right { right: -26px; }
.mm-add-btn.on-right.shifted { right: -36px; }
.mm-add-btn.on-left { left: -26px; }
.mm-add-btn.on-left.shifted { left: -36px; }
.mm-add-btn.on-root { right: -14px; bottom: -10px; top: auto; transform: scale(0.9); opacity: 0.92; }
.mm-node:hover .mm-add-btn,
.mm-node.selected .mm-add-btn {
  opacity: 1;
  transform: translateY(-50%) scale(1);
}
.mm-node:hover .mm-add-btn.on-root,
.mm-node.selected .mm-add-btn.on-root {
  transform: scale(1.08);
}

/* 抽屉与样式选择器 */
.drawer-path { margin: -10px 0 14px; font-size: 12px; color: #64748b; }
.d-sec { margin-bottom: 18px; }
.d-sec h4 { margin: 0 0 8px; font-size: 12px; color: #64748b; }
.d-desc { margin: 0; font-size: 13px; line-height: 1.65; color: #334155; }
.d-desc.muted { color: #94a3b8; }
.d-row-2 { display: grid; grid-template-columns: 1fr 96px; gap: 8px; }
.d-add-row { display: flex; gap: 8px; margin-top: 8px; }

.icon-picker {
  display: grid;
  grid-template-columns: repeat(8, 1fr);
  gap: 5px;
  margin-top: 8px;
}
.icon-picker.compact { grid-template-columns: repeat(8, 1fr); }
.ic-opt {
  height: 32px;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
  background: #fff;
  cursor: pointer;
  font-size: 16px;
  transition: all 0.15s;
}
.ic-opt:hover { border-color: #93c5fd; background: #f8fbff; }
.ic-opt.active { border-color: var(--primary); background: #eff6ff; box-shadow: 0 0 0 2px rgba(37, 99, 235, 0.14); }

.swatch-label { font-size: 11.5px; color: #64748b; margin-bottom: 6px; }
.swatch-row { display: flex; align-items: center; flex-wrap: wrap; gap: 8px; }
.swatch-dot {
  width: 24px; height: 24px; border-radius: 50%;
  border: 2px solid transparent; cursor: pointer; padding: 0;
  box-shadow: 0 1px 4px rgba(15, 23, 42, 0.14);
}
.swatch-dot.bg-dot { border-color: #cbd5e1; }
.swatch-dot.active { outline: 2px solid var(--primary); outline-offset: 2px; }
.color-input { width: 28px; height: 26px; padding: 0; border: none; background: transparent; cursor: pointer; }

.badge-cfg-box {
  background: #fbfcff;
  border: 1px solid #e5ebf5;
  border-radius: 12px;
  padding: 12px;
}
.upload-badge-row {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-top: 10px;
}
.badge-preview-mini {
  width: 40px; height: 40px; border-radius: 10px;
  background: #fff; border: 1px solid #e2e8f0;
  display: flex; align-items: center; justify-content: center;
  font-size: 20px; overflow: hidden; flex-shrink: 0;
}
.upload-btn {
  flex: 1;
  text-align: center;
  padding: 8px 12px;
  border-radius: 8px;
  border: 1px dashed #93c5fd;
  background: #eff6ff;
  color: var(--primary);
  font-size: 12px;
  font-weight: 600;
  cursor: pointer;
}
.upload-btn:hover { background: #dbeafe; }

.check-list { display: flex; flex-direction: column; gap: 7px; }
.d-task-row { display: flex; align-items: center; gap: 6px; }
.check-item {
  flex: 1; display: flex; align-items: flex-start; gap: 8px;
  padding: 9px 11px; border: 1px solid var(--border);
  border-radius: 9px; font-size: 12.5px; cursor: pointer;
}
.check-item.readonly { cursor: default; }
.check-item.checked { background: #f0fdf4; border-color: #bbf7d0; color: #166534; }
.check-item.checked span { text-decoration: line-through; opacity: 0.85; }
.ro-check {
  width: 16px; height: 16px; border-radius: 4px; flex-shrink: 0;
  display: inline-flex; align-items: center; justify-content: center;
  font-size: 10px; border: 1.5px solid #cbd5e1; color: transparent; background: #fff;
}
.check-item.checked .ro-check { background: #16a34a; border-color: #16a34a; color: #fff; }
.d-task-del {
  border: none; background: transparent; color: #94a3b8;
  width: 24px; height: 24px; border-radius: 6px; cursor: pointer;
}
.d-task-del:hover { background: #fef2f2; color: #dc2626; }
.note-box {
  background: #f8fafc; border: 1px solid #edf0f5; border-radius: 10px;
  padding: 10px 12px; font-size: 12.5px; color: #334155; line-height: 1.6;
}
.note-date { font-size: 11px; color: #94a3b8; margin-top: 6px; }
.drawer-footer { display: flex; justify-content: space-between; gap: 8px; }

/* 徽章动效展示弹窗 */
.bs-modal {
  text-align: center;
  padding: 6px 8px 4px;
}
.bs-stage {
  position: relative;
  width: 156px;
  height: 156px;
  margin: 0 auto 14px;
  display: flex;
  align-items: center;
  justify-content: center;
}
.bs-rays {
  position: absolute;
  inset: -12px;
  border-radius: 50%;
  background: repeating-conic-gradient(
    from 0deg,
    rgba(251, 191, 36, 0.28) 0deg 12deg,
    transparent 12deg 24deg
  );
  animation: bsSpin 18s linear infinite;
  -webkit-mask-image: radial-gradient(circle, #000 32%, transparent 70%);
  mask-image: radial-gradient(circle, #000 32%, transparent 70%);
}
.bs-ring {
  position: absolute;
  inset: 14px;
  border-radius: 50%;
  border: 2px solid rgba(245, 158, 11, 0.5);
  animation: bsPulse 2.4s ease-out infinite;
}
@keyframes bsSpin { to { transform: rotate(360deg); } }
@keyframes bsPulse {
  0% { transform: scale(0.92); opacity: 0.9; }
  100% { transform: scale(1.22); opacity: 0; }
}
.bs-medal-lg {
  position: relative;
  z-index: 2;
  width: 102px;
  height: 102px;
  border-radius: 28px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 50px;
  background: #f1f5f9;
  border: 3px solid #e2e8f0;
  filter: grayscale(1);
  opacity: 0.5;
  overflow: hidden;
  animation: bsPop 0.45s cubic-bezier(0.22, 1.4, 0.36, 1) both;
}
.bs-modal.unlocked .bs-medal-lg {
  filter: none;
  opacity: 1;
  box-shadow: 0 14px 32px rgba(245, 158, 11, 0.3);
}
.bs-modal.unlocked.rarity-bronze .bs-medal-lg { background: linear-gradient(135deg, #fff7ed, #fdba74); border-color: #f97316; }
.bs-modal.unlocked.rarity-silver .bs-medal-lg { background: linear-gradient(135deg, #ffffff, #cbd5e1); border-color: #64748b; }
.bs-modal.unlocked.rarity-gold .bs-medal-lg { background: linear-gradient(135deg, #fef3c7, #f59e0b); border-color: #d97706; }
.bs-modal.unlocked.rarity-legend .bs-medal-lg { background: linear-gradient(135deg, #ede9fe, #a78bfa, #fde68a); border-color: #7c3aed; }
@keyframes bsPop {
  from { transform: scale(0.65) rotate(-8deg); opacity: 0; }
  to { transform: scale(1) rotate(0); opacity: 1; }
}
.bs-modal h3 { margin: 0 0 8px; font-size: 20px; color: var(--text-main); }
.bs-desc { margin: 0 0 16px; font-size: 13.5px; color: var(--text-sub); line-height: 1.65; }
.bs-meta-card {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 10px 14px;
  background: #f8fafc;
  border: 1px solid #edf0f5;
  border-radius: 11px;
  font-size: 12.5px;
  color: #475569;
}
.bs-meta-card strong.ok { color: #059669; }

.trophy-celebrate { text-align: center; padding: 8px 6px 4px; }
.trophy-halo {
  width: 90px; height: 90px; margin: 0 auto 14px; border-radius: 50%;
  background: radial-gradient(circle, #fef3c7 0%, #fde68a 60%, rgba(253, 230, 138, 0) 75%);
  display: flex; align-items: center; justify-content: center; font-size: 44px; overflow: hidden;
}
.trophy-celebrate h3 { margin: 0 0 8px; }
.trophy-celebrate p { margin: 0 0 18px; font-size: 13px; color: var(--text-sub); line-height: 1.6; }

@media (max-width: 1024px) {
  .cp-workspace { grid-template-columns: 1fr; }
  .badge-sidebar { max-height: none; }
}
</style>
