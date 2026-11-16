import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import { fileURLToPath, URL } from 'node:url'

// https://vite.dev/config/
export default defineConfig({
  plugins: [vue()],
  resolve: {
    alias: {
      '@': fileURLToPath(new URL('./src', import.meta.url)),
    },
  },
  server: {
    host: '0.0.0.0',
    port: 5173,
    proxy: {
      // target 统一写 127.0.0.1 而不是 localhost：Node 17+ 会按 DNS 顺序把 localhost
      // 解析成 IPv6 的 ::1，而后端/Docker 端口映射只监听 IPv4，会报
      // ECONNREFUSED ::1:8080 导致 /api 与 /uploads 全部 502。
      '/api': {
        target: 'http://127.0.0.1:8080',
        changeOrigin: true,
      },
      // 图片本地存储（不使用云 OSS）：dev 下由后端 UploadStaticConfig 直出 /uploads/**
      // 生产环境这段代理不生效，图片走 Nginx location /uploads/
      '/uploads': {
        target: 'http://127.0.0.1:8080',
        changeOrigin: true,
      },
    },
  },
})