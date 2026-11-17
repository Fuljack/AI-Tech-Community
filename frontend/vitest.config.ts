import { fileURLToPath, URL } from 'node:url'
import { defineConfig } from 'vitest/config'

/**
 * 单测配置（与 vite.config.ts 分开：构建配置只关心打包，这里只关心测试）
 *  - environment: jsdom —— chat store 依赖 sessionStorage / window
 *  - include: 只收 src 下的 *.spec.ts，避免误扫 node_modules 与 e2e
 */
export default defineConfig({
  resolve: {
    alias: {
      '@': fileURLToPath(new URL('./src', import.meta.url)),
    },
  },
  test: {
    environment: 'jsdom',
    include: ['src/**/*.spec.ts'],
    // 组件/Store 测试不需要并发隔离到不同进程，保持默认线程池即可
    clearMocks: true,
  },
})
