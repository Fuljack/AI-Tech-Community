<script setup lang="ts">
/**
 * 主题切换按钮（Task-C014 / M12 / F12）
 *  - 一键在亮色 / 暗色之间切换
 *  - 状态持久化到 localStorage（由 useThemeStore 负责）
 *  - 图标：太阳（当前为暗色，点一下变亮）/ 月亮（当前为亮色，点一下变暗）
 *
 * 用 aria-label + aria-pressed 表达当前状态，读屏软件可正确播报。
 */
import { useThemeStore } from '@/shared/stores/theme'

const themeStore = useThemeStore()
</script>

<template>
  <button
    type="button"
    class="inline-flex h-9 w-9 items-center justify-center rounded-md border border-slate-200 bg-white text-slate-600 transition hover:border-emerald-400 hover:text-emerald-600 dark:border-slate-700 dark:bg-slate-800 dark:text-slate-300 dark:hover:border-emerald-500 dark:hover:text-emerald-400"
    :aria-label="themeStore.isDark ? '切换到亮色模式' : '切换到暗色模式'"
    :aria-pressed="themeStore.isDark"
    :title="themeStore.isDark ? '切换到亮色模式' : '切换到暗色模式'"
    @click="themeStore.toggle()"
  >
    <!-- 月亮：当前亮色，点击进入暗色 -->
    <svg
      v-if="!themeStore.isDark"
      aria-hidden
      class="h-4 w-4"
      fill="none"
      stroke="currentColor"
      stroke-width="2"
      viewBox="0 0 24 24"
    >
      <path d="M21 12.8A9 9 0 1 1 11.2 3a7 7 0 0 0 9.8 9.8Z" stroke-linejoin="round" />
    </svg>
    <!-- 太阳：当前暗色，点击回到亮色 -->
    <svg
      v-else
      aria-hidden
      class="h-4 w-4"
      fill="none"
      stroke="currentColor"
      stroke-width="2"
      viewBox="0 0 24 24"
    >
      <circle cx="12" cy="12" r="4" />
      <path
        d="M12 2v2M12 20v2M4.9 4.9l1.4 1.4M17.7 17.7l1.4 1.4M2 12h2M20 12h2M4.9 19.1l1.4-1.4M17.7 6.3l1.4-1.4"
        stroke-linecap="round"
      />
    </svg>
  </button>
</template>
