import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import { fileURLToPath, URL } from 'node:url'

export default defineConfig({
  plugins: [vue()],
  base: '/',
  resolve: {
    alias: {
      '@': fileURLToPath(new URL('./src', import.meta.url)),
    },
  },
  server: {
    port: 5173,
    host: true,
    proxy: {
      // M1 后端：/api 反向代理到 Spring Boot（默认 8080）
      '/api': { target: 'http://localhost:8080', changeOrigin: true },
      // 上传文件（Logo / 头像 / 封面 / 正文图片）走后端静态服务
      '/upload': { target: 'http://localhost:8080', changeOrigin: true },
      // 本地开发代理管理后台到同源 /admin/，与生产环境保持一致（共享 localStorage.site_token）
      '/admin': { target: 'http://localhost:5174', changeOrigin: true, ws: true },
    },
  },
})
