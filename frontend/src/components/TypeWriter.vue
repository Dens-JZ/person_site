<script setup lang="ts">
import { onMounted, onUnmounted, ref } from 'vue'

const props = defineProps<{
  phrases: string[]
  typeSpeed?: number
  deleteSpeed?: number
  holdTime?: number
}>()

const text = ref('')
const cursorVisible = ref(true)
let timer: number | undefined

function loop() {
  let phraseIdx = 0
  let charIdx = 0
  let deleting = false
  const typePhase = props.typeSpeed ?? 120
  const deletePhase = props.deleteSpeed ?? 55
  const hold = props.holdTime ?? 1600

  const tick = () => {
    const current = props.phrases[phraseIdx]
    if (!deleting) {
      charIdx++
      text.value = current.slice(0, charIdx)
      if (charIdx >= current.length) {
        deleting = true
        timer = window.setTimeout(tick, hold)
        return
      }
      timer = window.setTimeout(tick, typePhase)
    } else {
      charIdx--
      text.value = current.slice(0, charIdx)
      if (charIdx <= 0) {
        deleting = false
        phraseIdx = (phraseIdx + 1) % props.phrases.length
        timer = window.setTimeout(tick, typePhase)
        return
      }
      timer = window.setTimeout(tick, deletePhase)
    }
  }
  tick()
}

onMounted(() => {
  loop()
  window.setInterval(() => (cursorVisible.value = !cursorVisible.value), 520)
})
onUnmounted(() => timer && clearTimeout(timer))
</script>

<template>
  <span class="typewriter">
    <span>{{ text }}</span>
    <span class="cursor" :class="{ off: !cursorVisible }">|</span>
  </span>
</template>

<style scoped>
/* 颜色继承父容器（如首页 Hero 的品牌蓝），不再写死白色 */
.typewriter {
  font-weight: 600;
  color: inherit;
}
.cursor {
  color: inherit;
  opacity: 0.85;
  margin-left: 2px;
  transition: opacity 0.3s;
}
.cursor.off {
  opacity: 0;
}
</style>
