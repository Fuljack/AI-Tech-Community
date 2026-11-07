<script setup lang="ts">
/**
 * 前台页面统一布局 SiteLayout
 *  - 顶部全局导航（SiteNav）：保证任意页面都能回到首页
 *  - 底部统一 Footer：首页 / 关于页原本各自带 footer，统一收敛到这里
 *  - 管理端路由（/admin/**）不套用本布局，走自己的 AdminLayout
 */
import { computed, onMounted } from 'vue'
import { useRoute, RouterView } from 'vue-router'
import SiteNav from '@/components/layout/SiteNav.vue'
import AiFab from '@/components/business/AiFab.vue'
import { useSiteStore } from '@/stores/site'

const route = useRoute()
const siteStore = useSiteStore()

onMounted(() => siteStore.load())

// 管理端使用独立布局，不加前台导航
const showSiteChrome = computed(() => !route.path.startsWith('/admin'))
</script>

<template>
  <div class="flex min-h-screen flex-col bg-white dark:bg-slate-900">
    <SiteNav v-if="showSiteChrome" class="print:hidden" />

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
