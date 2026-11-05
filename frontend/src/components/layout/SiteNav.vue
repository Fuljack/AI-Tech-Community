<script setup lang="ts">
/**
 * 全站导航栏 SiteNav
 *  - 所有前台页面共用，保证任意页面都能一键回到首页
 *  - 移动端折叠为抽屉（汉堡按钮）
 *  - 当前路由高亮；首页高亮为 logo 回链
 *  - 右侧挂主题切换按钮（Task-C014）
 */
import { ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import ThemeToggle from '@/components/business/ThemeToggle.vue'

interface NavItem {
  label: string
  to: string
}

const NAV_ITEMS: NavItem[] = [
  { label: '首页', to: '/' },
  { label: '关于', to: '/about' },
  { label: '项目', to: '/projects' },
  { label: '博客', to: '/blog' },
  { label: 'AI 助手', to: '/ai' },
  { label: '简历', to: '/resume' },
]

const route = useRoute()
const menuOpen = ref(false)

// 路由变化后自动收起移动端菜单
watch(() => route.fullPath, () => { menuOpen.value = false })

const isActive = (to: string) =>
  to === '/' ? route.path === '/' : route.path === to || route.path.startsWith(to + '/')
</script>

<template>
  <header class="sticky top-0 z-50 border-b border-slate-200 bg-white/95 backdrop-blur dark:border-slate-800 dark:bg-slate-900/95">
    <div class="mx-auto flex h-16 max-w-[1120px] items-center gap-4 px-6 sm:px-12">
      <!-- Logo · 始终是回首页的入口 -->
      <RouterLink
        to="/"
        class="flex shrink-0 items-center gap-2.5 text-lg font-bold tracking-tight text-slate-900 transition hover:text-emerald-600 dark:text-slate-100 dark:hover:text-emerald-400"
        aria-label="回到首页"
      >
        <span
          class="flex h-8 w-8 items-center justify-center rounded-lg bg-gradient-to-br from-emerald-400 to-cyan-500 font-black text-slate-950"
        >
          A
        </span>
        <span class="hidden sm:inline">袁正宇</span>
      </RouterLink>

      <!-- 桌面端导航 -->
      <nav class="ml-auto hidden items-center gap-1 md:flex" aria-label="主导航">
        <RouterLink
          v-for="item in NAV_ITEMS"
          :key="item.to"
          :to="item.to"
          class="rounded-md px-3 py-2 text-sm font-medium transition"
          :class="
            isActive(item.to)
              ? 'bg-emerald-50 text-emerald-700 dark:bg-emerald-500/15 dark:text-emerald-300'
              : 'text-slate-600 hover:bg-slate-100 hover:text-slate-900 dark:text-slate-400 dark:hover:bg-slate-800 dark:hover:text-slate-100'
          "
          :aria-current="isActive(item.to) ? 'page' : undefined"
        >
          {{ item.label }}
        </RouterLink>

        <RouterLink
          to="/search"
          class="ml-1 inline-flex items-center gap-1.5 rounded-md border border-slate-200 px-3 py-2 text-sm font-medium text-slate-600 transition hover:border-emerald-400 hover:text-emerald-600 dark:border-slate-700 dark:text-slate-300 dark:hover:border-emerald-500 dark:hover:text-emerald-400"
        >
          <svg
            aria-hidden
            class="h-4 w-4"
            fill="none"
            stroke="currentColor"
            stroke-width="2"
            viewBox="0 0 24 24"
          >
            <circle cx="11" cy="11" r="7" />
            <path d="m20 20-3.5-3.5" stroke-linecap="round" />
          </svg>
          搜索
        </RouterLink>

        <div class="ml-1">
          <ThemeToggle />
        </div>
      </nav>

      <!-- 移动端汉堡按钮 -->
      <button
        type="button"
        class="ml-auto inline-flex h-10 w-10 items-center justify-center rounded-md text-slate-600 transition hover:bg-slate-100 md:hidden dark:text-slate-300 dark:hover:bg-slate-800"
        :aria-expanded="menuOpen"
        aria-label="打开导航菜单"
        @click="menuOpen = !menuOpen"
      >
        <svg
          v-if="!menuOpen"
          aria-hidden
          class="h-5 w-5"
          fill="none"
          stroke="currentColor"
          stroke-width="2"
          viewBox="0 0 24 24"
        >
          <path d="M4 7h16M4 12h16M4 17h16" stroke-linecap="round" />
        </svg>
        <svg
          v-else
          aria-hidden
          class="h-5 w-5"
          fill="none"
          stroke="currentColor"
          stroke-width="2"
          viewBox="0 0 24 24"
        >
          <path d="M6 6l12 12M18 6L6 18" stroke-linecap="round" />
        </svg>
      </button>
    </div>

    <!-- 移动端抽屉 -->
    <nav
      v-if="menuOpen"
      class="border-t border-slate-200 bg-white px-6 py-3 md:hidden dark:border-slate-800 dark:bg-slate-900"
      aria-label="移动端导航"
    >
      <RouterLink
        v-for="item in NAV_ITEMS"
        :key="item.to"
        :to="item.to"
        class="block rounded-md px-3 py-2.5 text-sm font-medium transition"
        :class="
          isActive(item.to)
            ? 'bg-emerald-50 text-emerald-700 dark:bg-emerald-500/15 dark:text-emerald-300'
            : 'text-slate-600 hover:bg-slate-100 hover:text-slate-900 dark:text-slate-400 dark:hover:bg-slate-800 dark:hover:text-slate-100'
        "
      >
        {{ item.label }}
      </RouterLink>
      <RouterLink
        to="/search"
        class="block rounded-md px-3 py-2.5 text-sm font-medium text-slate-600 transition hover:bg-slate-100 hover:text-slate-900 dark:text-slate-400 dark:hover:bg-slate-800 dark:hover:text-slate-100"
      >
        搜索
      </RouterLink>
      <div class="flex items-center justify-between px-3 py-2.5">
        <span class="text-sm font-medium text-slate-600 dark:text-slate-400">主题</span>
        <ThemeToggle />
      </div>
    </nav>
  </header>
</template>
