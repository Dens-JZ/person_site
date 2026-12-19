<script setup lang="ts">
import { watch } from 'vue'
import { profile } from '@/stores/portfolio'

/**
 * 浏览器标签页图标跟随后台「站点 Logo」：
 * - 默认使用静态 /favicon.png（与当前 Logo 一致）
 * - 后台配置了 logo_image 时，运行时自动切换为上传的图片
 */
watch(
  () => profile.value.logoImage,
  (img) => {
    if (!img) return
    let link = document.querySelector<HTMLLinkElement>('link[rel="icon"]')
    if (!link) {
      link = document.createElement('link')
      link.rel = 'icon'
      document.head.appendChild(link)
    }
    link.removeAttribute('type')
    link.href = img
  },
  { immediate: true },
)
</script>

<template>
  <router-view />
</template>
