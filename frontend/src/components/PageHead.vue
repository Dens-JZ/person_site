<script setup lang="ts">
/**
 * 子页面头区（纸感极简风格）：
 * 居中标题 + 副标题 + 一条品牌渐变短线，配合 DefaultLayout 的纸感整页背景使用。
 */
defineProps<{
  title: string
  subtitle?: string
}>()
</script>

<template>
  <header class="page-head">
    <h1 class="page-title">{{ title }}</h1>
    <p v-if="subtitle" class="page-subtitle">{{ subtitle }}</p>
    <span class="title-line" aria-hidden="true" />
  </header>
</template>

<style scoped>
.page-head {
  position: relative;
  text-align: center;
  padding: 12px 0 40px;
}

.page-title {
  margin: 0 0 10px;
  font-size: 30px;
  font-weight: 700;
  letter-spacing: 1px;
  color: var(--text-main);
}

.page-subtitle {
  margin: 0;
  color: var(--text-sub);
  font-size: 14px;
}

/* 纸感细节：标题下一条极细的品牌渐变短线 */
.title-line {
  display: block;
  width: 36px;
  height: 2px;
  border-radius: 2px;
  margin: 20px auto 0;
  background: linear-gradient(90deg, var(--primary), #7c3aed);
  opacity: 0.55;
}

@media (max-width: 768px) {
  .page-head {
    padding: 4px 0 28px;
  }
  .page-title {
    font-size: 24px;
  }
}
</style>
