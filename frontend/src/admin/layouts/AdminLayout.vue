<script setup lang="ts">
/**
 * 管理端布局：左侧导航 + 顶部用户条 + 右侧 <router-view>。
 * Task-C012（后台编辑器）起使用。
 *
 * 侧边导航项集中在 NAV_ITEMS，新增模块在这里加一行即可。
 */
import { computed, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAdminStore } from '@/admin/stores/admin'
import { logout as apiLogout } from '@/shared/api/auth'
import ThemeToggle from '@/shared/components/ThemeToggle.vue'

interface NavItem {
  label: string
  to: string
  icon: string
  matchPrefix?: string
}

const NAV_ITEMS: NavItem[] = [
  { label: 'Dashboard', to: '/admin/dashboard', icon: '◧', matchPrefix: '/admin/dashboard' },
  { label: '文章管理', to: '/admin/articles', icon: '✎', matchPrefix: '/admin/articles' },
  { label: '项目管理', to: '/admin/projects', icon: '◫', matchPrefix: '/admin/projects' },
  { label: '留言管理', to: '/admin/messages', icon: '✉', matchPrefix: '/admin/messages' },
  { label: '个人资料', to: '/admin/profile', icon: '☺', matchPrefix: '/admin/profile' },
  { label: '系统设置', to: '/admin/settings', icon: '⚙', matchPrefix: '/admin/settings' },
]

const router = useRouter()
const route = useRoute()
const adminStore = useAdminStore()
const collapsed = ref(false)

const activeKey = computed(() => {
  const path = route.path
  // 编辑页 / 新建页都属于对应模块，保持父级高亮
  const match = NAV_ITEMS.find((n) => path.startsWith(n.matchPrefix ?? n.to))
  return match?.to ?? path
})

async function onLogout() {
  try {
    await apiLogout()
  } catch {
    // 忽略服务端错误：JWT 无状态，客户端丢弃 token 即可
  } finally {
    adminStore.clear()
    await router.replace('/admin/login')
  }
}

function isActive(to: string) {
  return route.path === to || route.path.startsWith(to + '/')
}
</script>

<template>
  <div class="min-h-screen bg-slate-50 text-slate-900 flex dark:bg-slate-900 dark:text-slate-100">
    <!-- 侧边栏 -->
    <aside
      class="bg-white border-r border-slate-200 flex flex-col transition-all duration-200 dark:bg-slate-950 dark:border-slate-800"
      :class="collapsed ? 'w-16' : 'w-56'"
    >
      <div class="h-14 flex items-center px-4 border-b border-slate-200 gap-3 dark:border-slate-800">
        <div class="flex h-8 w-8 items-center justify-center rounded-lg bg-gradient-to-br from-emerald-400 to-cyan-500 text-slate-950 font-black shrink-0">
          A
        </div>
        <span v-if="!collapsed" class="font-semibold tracking-tight">Tech Admin</span>
        <button
          class="ml-auto text-slate-400 hover:text-slate-700 transition dark:hover:text-slate-200"
          :title="collapsed ? '展开' : '收起'"
          @click="collapsed = !collapsed"
        >
          {{ collapsed ? '»' : '«' }}
        </button>
      </div>

      <nav class="flex-1 py-4 px-2 space-y-1">
        <RouterLink
          v-for="item in NAV_ITEMS"
          :key="item.to"
          :to="item.to"
          class="flex items-center gap-3 px-3 py-2 rounded-md text-sm transition"
          :class="
            isActive(item.to)
              ? 'bg-emerald-50 text-emerald-700 font-medium dark:bg-emerald-500/15 dark:text-emerald-300'
              : 'text-slate-600 hover:bg-slate-100 hover:text-slate-900 dark:text-slate-400 dark:hover:bg-slate-800 dark:hover:text-slate-100'
          "
        >
          <span class="text-base w-5 text-center shrink-0">{{ item.icon }}</span>
          <span v-if="!collapsed">{{ item.label }}</span>
        </RouterLink>
      </nav>

      <div class="p-3 border-t border-slate-200 text-xs text-slate-400 dark:border-slate-800 dark:text-slate-500" v-if="!collapsed">
        v0.1 · P1
      </div>
    </aside>

    <!-- 右侧主区域 -->
    <div class="flex-1 flex flex-col min-w-0">
      <header class="h-14 bg-white border-b border-slate-200 flex items-center px-6 gap-4 shrink-0 dark:bg-slate-950 dark:border-slate-800">
        <h2 class="text-sm font-medium text-slate-700 dark:text-slate-300">
          {{ NAV_ITEMS.find((n) => n.to === activeKey)?.label ?? 'Admin' }}
        </h2>
        <div class="ml-auto flex items-center gap-3 text-sm">
          <span class="text-slate-500 dark:text-slate-400">
            <span class="text-slate-900 font-medium dark:text-slate-100">
              {{ adminStore.admin?.nickname || adminStore.admin?.username || 'Admin' }}
            </span>
          </span>
          <ThemeToggle />
          <button
            class="rounded-md border border-slate-300 px-3 py-1.5 hover:bg-slate-100 transition text-slate-700 dark:border-slate-600 dark:text-slate-300 dark:hover:bg-slate-800"
            @click="onLogout"
          >
            退出
          </button>
        </div>
      </header>

      <main class="flex-1 overflow-auto">
        <RouterView />
      </main>
    </div>
  </div>
</template>
