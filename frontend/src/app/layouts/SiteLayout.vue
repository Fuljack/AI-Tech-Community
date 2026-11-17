<script setup lang="ts">
/**
 * 前台页面统一布局 SiteLayout（Task-D019 重构）
 *  - 取消全站顶栏导航（SiteNav）：首页恢复单页纵向叙事（#about / #skills / #projects /
 *    #articles / #messages / #contact 锚点即导航），子页面只保留必要详情页
 *  - 保留两枚极简浮动入口，替代原导航栏职责，不做吸顶条：
 *      · 左上「返回首页」——仅非首页显示，解决子页面无回首页入口
 *      · 右上「主题切换」——全站显示，替代原导航栏里的 ThemeToggle
 *  - 底部统一 Footer：首页 / 关于页原本各自带 footer，统一收敛到这里
 *  - 管理端路由（/admin/**）不套用本布局，走自己的 AdminLayout
 */
import { computed, onMounted } from 'vue'
import { useRoute, RouterView } from 'vue-router'
import ThemeToggle from '@/shared/components/ThemeToggle.vue'
import AiFab from '@/features/ai/components/AiFab.vue'
import { useSiteStore } from '@/shared/stores/site'

const route = useRoute()
const siteStore = useSiteStore()

onMounted(() => siteStore.load())

// 管理端使用独立布局，不加前台页脚 / 悬浮入口
const showSiteChrome = computed(() => !route.path.startsWith('/admin'))
// 首页自身即导航起点，无需「返回首页」
const isHome = computed(() => route.path === '/')
</script>

<template>
  <div class="flex min-h-screen flex-col bg-white dark:bg-slate-900">
    <!-- 浮动入口：非吸顶、不占布局高度，滚动时始终可点 -->
    <template v-if="showSiteChrome">
      <RouterLink
        v-if="!isHome"
        to="/"
        class="fixed left-4 top-4 z-40 inline-flex h-9 items-center gap-1.5 rounded-full border border-slate-200 bg-white/90 px-3 text-xs font-medium text-slate-600 backdrop-blur transition hover:border-emerald-400 hover:text-emerald-600 focus:outline-none focus-visible:ring-2 focus-visible:ring-emerald-400 dark:border-slate-700 dark:bg-slate-800/90 dark:text-slate-300 dark:hover:border-emerald-500 dark:hover:text-emerald-400 print:hidden"
        aria-label="返回首页"
      >
        <svg aria-hidden class="h-3.5 w-3.5" fill="none" stroke="currentColor" stroke-width="2" viewBox="0 0 24 24">
          <path d="M15 18l-6-6 6-6" stroke-linecap="round" stroke-linejoin="round" />
        </svg>
        首页
      </RouterLink>

      <div class="fixed right-4 top-4 z-40 print:hidden">
        <ThemeToggle />
      </div>
    </template>

    <div class="flex-1">
      <RouterView />
    </div>

    <footer v-if="showSiteChrome" class="print:hidden bg-slate-900 text-slate-500 dark:bg-slate-950 dark:text-slate-400">
      <div class="mx-auto max-w-[1120px] px-6 py-8 text-center text-xs sm:px-12">
        © {{ new Date().getFullYear() }} {{ siteStore.name }} · Built with Vue 3 + Vite
      </div>
    </footer>

    <!-- 全站唯一 AI 助手入口：右下角悬浮球 → 对话面板（打印时隐藏） -->
    <AiFab v-if="showSiteChrome" />
  </div>
</template>
