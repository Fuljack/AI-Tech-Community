<script setup lang="ts">
/**
 * 管理端 Dashboard（Task-C012 起使用 AdminLayout 布局）。
 * - 顶部快捷入口：写文章 / 新建项目
 * - 访问统计（Task-C011 / M10）：当日 / 昨日 PV-UV、近 7 日趋势、页面分布
 */
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useAdminStore } from '@/admin/stores/admin'
import { fetchStatsOverview, type StatsOverview } from '@/admin/api/admin'

const router = useRouter()
const adminStore = useAdminStore()

const stats = ref<StatsOverview | null>(null)
const statsError = ref('')

async function loadStats() {
  statsError.value = ''
  try {
    const res = await fetchStatsOverview()
    stats.value = res.data
  } catch (e) {
    statsError.value = (e as { message?: string })?.message ?? '统计数据加载失败'
  }
}

onMounted(loadStats)

/** 趋势图按 PV 归一化，最高的一根占满高度 */
const trendBars = computed(() => {
  const trend = stats.value?.trend ?? []
  const max = Math.max(1, ...trend.map((d) => d.pv))
  return trend.map((d) => ({
    ...d,
    heightPercent: Math.round((d.pv / max) * 100),
  }))
})

const maxPagePv = computed(() =>
  Math.max(1, ...(stats.value?.topPages ?? []).map((p) => p.pv)),
)

/** 页面路径转中文标签，仅覆盖已知路由 */
const PATH_LABEL: Record<string, string> = {
  '/': '首页',
  '/about': '首页 · 关于我',
  '/#about': '首页 · 关于我',
  '/projects': '项目列表',
  '/blog': '博客列表',
  '/resume': '简历',
}

function pathLabel(path: string) {
  if (PATH_LABEL[path]) return PATH_LABEL[path]
  if (path.startsWith('/blog/')) return '文章详情'
  if (path.startsWith('/projects/')) return '项目详情'
  return path
}

function formatDate(date: string) {
  return date.length >= 10 ? date.slice(5) : date
}
</script>

<template>
  <section class="mx-auto max-w-[1120px] px-6 py-10">
    <div class="grid grid-cols-1 md:grid-cols-3 gap-6">
      <div class="rounded-xl bg-white border border-slate-200 p-6 shadow-sm dark:border-slate-800 dark:bg-slate-800">
        <p class="text-xs uppercase tracking-wider text-slate-500 dark:text-slate-400">登录账号</p>
        <p class="mt-2 text-xl font-semibold">{{ adminStore.admin?.username }}</p>
        <p class="mt-1 text-sm text-slate-500 dark:text-slate-400">
          昵称：{{ adminStore.admin?.nickname || '—' }}
        </p>
      </div>
      <div class="rounded-xl bg-white border border-slate-200 p-6 shadow-sm dark:border-slate-800 dark:bg-slate-800">
        <p class="text-xs uppercase tracking-wider text-slate-500 dark:text-slate-400">Token 状态</p>
        <p class="mt-2 text-xl font-semibold text-emerald-600 dark:text-emerald-400">已登录</p>
        <p class="mt-1 text-sm text-slate-500 dark:text-slate-400">有效期 7 天</p>
      </div>
      <div class="rounded-xl bg-white border border-slate-200 p-6 shadow-sm dark:border-slate-800 dark:bg-slate-800">
        <p class="text-xs uppercase tracking-wider text-slate-500 dark:text-slate-400">当前阶段</p>
        <p class="mt-2 text-xl font-semibold">P1 · 主题切换</p>
        <p class="mt-1 text-sm text-slate-500 dark:text-slate-400">Task-C014</p>
      </div>
    </div>

    <!-- 访问统计（Task-C011 / M10） -->
    <div class="mt-8">
      <div class="mb-4 flex items-center justify-between">
        <h3 class="text-sm font-semibold text-slate-700 dark:text-slate-300">访问统计</h3>
        <span class="text-xs text-slate-500 dark:text-slate-400">{{ stats?.date ?? '—' }}</span>
      </div>

      <div v-if="statsError" class="rounded-md border border-rose-200 bg-rose-50 px-4 py-2 text-sm text-rose-700 dark:border-rose-500/40 dark:bg-rose-500/10 dark:text-rose-300">
        {{ statsError }}
      </div>

      <div class="grid grid-cols-2 lg:grid-cols-4 gap-4">
        <div class="rounded-xl bg-white border border-slate-200 p-5 shadow-sm dark:border-slate-800 dark:bg-slate-800">
          <p class="text-xs uppercase tracking-wider text-slate-500 dark:text-slate-400">今日 PV</p>
          <p class="mt-2 text-3xl font-semibold tabular-nums text-slate-900 dark:text-slate-100">
            {{ stats?.todayPv ?? '—' }}
          </p>
          <p class="mt-1 text-xs text-slate-400 dark:text-slate-500">页面浏览量</p>
        </div>
        <div class="rounded-xl bg-white border border-slate-200 p-5 shadow-sm dark:border-slate-800 dark:bg-slate-800">
          <p class="text-xs uppercase tracking-wider text-slate-500 dark:text-slate-400">今日 UV</p>
          <p class="mt-2 text-3xl font-semibold tabular-nums text-emerald-600 dark:text-emerald-400">
            {{ stats?.todayUv ?? '—' }}
          </p>
          <p class="mt-1 text-xs text-slate-400 dark:text-slate-500">独立访客（按 IP）</p>
        </div>
        <div class="rounded-xl bg-white border border-slate-200 p-5 shadow-sm dark:border-slate-800 dark:bg-slate-800">
          <p class="text-xs uppercase tracking-wider text-slate-500 dark:text-slate-400">昨日 PV</p>
          <p class="mt-2 text-3xl font-semibold tabular-nums text-slate-700 dark:text-slate-300">
            {{ stats?.yesterdayPv ?? '—' }}
          </p>
          <p class="mt-1 text-xs text-slate-400 dark:text-slate-500">昨日浏览量</p>
        </div>
        <div class="rounded-xl bg-white border border-slate-200 p-5 shadow-sm dark:border-slate-800 dark:bg-slate-800">
          <p class="text-xs uppercase tracking-wider text-slate-500 dark:text-slate-400">昨日 UV</p>
          <p class="mt-2 text-3xl font-semibold tabular-nums text-slate-700 dark:text-slate-300">
            {{ stats?.yesterdayUv ?? '—' }}
          </p>
          <p class="mt-1 text-xs text-slate-400 dark:text-slate-500">昨日独立访客</p>
        </div>
      </div>

      <div class="mt-4 grid grid-cols-1 lg:grid-cols-2 gap-4">
        <!-- 近 7 日趋势 -->
        <div class="rounded-xl bg-white border border-slate-200 p-5 shadow-sm dark:border-slate-800 dark:bg-slate-800">
          <p class="text-xs uppercase tracking-wider text-slate-500 dark:text-slate-400">近 7 日 PV 趋势</p>
          <div v-if="!trendBars.length" class="mt-6 text-sm text-slate-400 dark:text-slate-500">暂无数据</div>
          <div v-else class="mt-5 flex gap-2">
            <div
              v-for="d in trendBars"
              :key="d.date"
              class="flex flex-1 flex-col items-center gap-1.5"
              :title="`${d.date} · PV ${d.pv} / UV ${d.uv}`"
            >
              <span class="text-xs tabular-nums text-slate-500 dark:text-slate-400">{{ d.pv }}</span>
              <!-- 轨道固定高度，柱子用百分比填充轨道（父级需有确定高度才能解析 %） -->
              <div class="flex h-24 w-full items-end">
                <div
                  class="w-full rounded-t bg-gradient-to-t from-emerald-500 to-cyan-400 transition-all"
                  :style="{ height: `${Math.max(d.heightPercent, 2)}%` }"
                />
              </div>
              <span class="text-[10px] text-slate-400 dark:text-slate-500">{{ formatDate(d.date) }}</span>
            </div>
          </div>
        </div>

        <!-- 当日页面分布 -->
        <div class="rounded-xl bg-white border border-slate-200 p-5 shadow-sm dark:border-slate-800 dark:bg-slate-800">
          <p class="text-xs uppercase tracking-wider text-slate-500 dark:text-slate-400">今日页面访问分布</p>
          <div v-if="!stats?.topPages?.length" class="mt-6 text-sm text-slate-400 dark:text-slate-500">暂无数据</div>
          <ul v-else class="mt-4 space-y-2.5">
            <li v-for="p in stats.topPages" :key="p.path" class="text-sm">
              <div class="flex items-baseline justify-between gap-3">
                <span class="truncate text-slate-700 dark:text-slate-300">
                  {{ pathLabel(p.path) }}
                  <span class="ml-1 text-xs text-slate-400 dark:text-slate-500">{{ p.path }}</span>
                </span>
                <span class="shrink-0 text-xs tabular-nums text-slate-500 dark:text-slate-400">
                  PV {{ p.pv }} · UV {{ p.uv }}
                </span>
              </div>
              <div class="mt-1 h-1.5 w-full rounded-full bg-slate-100 dark:bg-slate-700">
                <div
                  class="h-1.5 rounded-full bg-emerald-500"
                  :style="{ width: `${Math.round((p.pv / maxPagePv) * 100)}%` }"
                />
              </div>
            </li>
          </ul>
        </div>
      </div>
    </div>

    <div class="mt-8 grid grid-cols-1 md:grid-cols-2 gap-6">
      <button
        class="group text-left rounded-xl border border-slate-200 bg-white p-6 hover:border-emerald-400 hover:shadow-sm transition dark:border-slate-800 dark:bg-slate-800 dark:hover:border-emerald-500"
        @click="router.push('/admin/articles/new')"
      >
        <p class="text-xs uppercase tracking-wider text-slate-500 dark:text-slate-400">快速入口</p>
        <p class="mt-2 text-lg font-semibold text-slate-900 group-hover:text-emerald-700 dark:text-slate-100 dark:group-hover:text-emerald-300">
          ✎ 写新文章
        </p>
        <p class="mt-1 text-sm text-slate-500 dark:text-slate-400">创建一篇新的 Markdown 文章</p>
      </button>
      <button
        class="group text-left rounded-xl border border-slate-200 bg-white p-6 hover:border-emerald-400 hover:shadow-sm transition dark:border-slate-800 dark:bg-slate-800 dark:hover:border-emerald-500"
        @click="router.push('/admin/projects/new')"
      >
        <p class="text-xs uppercase tracking-wider text-slate-500 dark:text-slate-400">快速入口</p>
        <p class="mt-2 text-lg font-semibold text-slate-900 group-hover:text-emerald-700 dark:text-slate-100 dark:group-hover:text-emerald-300">
          ◫ 新建项目
        </p>
        <p class="mt-1 text-sm text-slate-500 dark:text-slate-400">展示一个新作品到「项目」页</p>
      </button>
      <button
        class="group text-left rounded-xl border border-slate-200 bg-white p-6 hover:border-emerald-400 hover:shadow-sm transition dark:border-slate-800 dark:bg-slate-800 dark:hover:border-emerald-500"
        @click="router.push('/admin/messages')"
      >
        <p class="text-xs uppercase tracking-wider text-slate-500 dark:text-slate-400">快速入口</p>
        <p class="mt-2 text-lg font-semibold text-slate-900 group-hover:text-emerald-700 dark:text-slate-100 dark:group-hover:text-emerald-300">
          ✉ 管理留言
        </p>
        <p class="mt-1 text-sm text-slate-500 dark:text-slate-400">查看访客留言，显示 / 隐藏</p>
      </button>
    </div>
  </section>
</template>
