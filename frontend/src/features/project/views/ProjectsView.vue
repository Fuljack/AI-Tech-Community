<script setup lang="ts">
/**
 * 项目列表页 ProjectsView（Task-B006 / F03）
 *  - 顶部 Banner（标题 + 简介）
 *  - 分类筛选（全部 / Web / AI / MiniProgram / Tool）
 *  - 项目卡片网格 + 分页器
 *  - 卡片点击跳 /projects/:id
 */
import { computed } from 'vue'
import { RouterLink } from 'vue-router'
import ProjectCard from '@/shared/components/ProjectCard.vue'
import SectionHeader from '@/shared/components/SectionHeader.vue'
import { useProjectsData } from '@/features/project/composables/useProjectsData'

const CATEGORIES = [
  { value: '', label: '全部' },
  { value: 'AI', label: 'AI' },
  { value: 'MiniProgram', label: '小程序' },
  { value: 'Tool', label: '工具' },
]

const { category, current, size, records, total, loading, setCategory, setPage } =
  useProjectsData({ pageSize: 12 })

const totalPages = computed(() => Math.max(1, Math.ceil(total.value / size.value)))
const pageNumbers = computed(() => Array.from({ length: totalPages.value }, (_, i) => i + 1))
</script>

<template>
  <main class="bg-white text-slate-900 dark:bg-slate-900 dark:text-slate-100">
    <!-- Banner -->
    <section class="bg-slate-900 text-slate-100 dark:bg-slate-950">
      <div class="mx-auto max-w-[1120px] px-6 py-20 sm:px-12 sm:py-28">
        <p class="mb-3 text-sm font-semibold uppercase tracking-[0.18em] text-emerald-400">
          Projects
        </p>
        <h1 class="text-4xl font-bold tracking-tight sm:text-5xl">项目展示</h1>
        <p class="mt-4 max-w-2xl text-base text-slate-400 dark:text-slate-400 sm:text-lg">
          这里汇总了我最近在做的、能完整讲清楚的项目。点击卡片可查看详细介绍、技术栈与链接。
        </p>
      </div>
    </section>

    <!-- 列表 -->
    <section class="bg-slate-50 dark:bg-slate-950">
      <div class="mx-auto max-w-[1120px] px-6 py-16 sm:px-12 sm:py-20">
        <SectionHeader
          index="01."
          title="所有项目"
          :caption="`共 ${total} 个项目 · 当前分类：${category || '全部'}`"
        />

        <!-- 分类筛选 -->
        <div class="mb-8 flex flex-wrap gap-2">
          <button
            v-for="c in CATEGORIES"
            :key="c.value || 'all'"
            type="button"
            class="rounded-full border px-4 py-1.5 text-sm transition"
            :class="
              category === c.value
                ? 'border-emerald-500 bg-emerald-500 text-white'
                : 'border-slate-200 bg-white text-slate-600 hover:border-emerald-400 hover:text-emerald-600 dark:border-slate-700 dark:bg-slate-800 dark:text-slate-300 dark:hover:border-emerald-500 dark:hover:text-emerald-400'
            "
            @click="setCategory(c.value)"
          >
            {{ c.label }}
          </button>

          <RouterLink
            to="/search"
            class="inline-flex items-center gap-1.5 rounded-full border border-slate-200 bg-white px-4 py-1.5 text-sm text-slate-600 transition hover:border-emerald-400 hover:text-emerald-600 dark:border-slate-700 dark:bg-slate-800 dark:text-slate-300 dark:hover:border-emerald-500 dark:hover:text-emerald-400"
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
            全站搜索
          </RouterLink>
        </div>

        <!-- 网格 -->
        <div v-if="loading" class="py-12 text-center text-slate-400 dark:text-slate-500">加载中...</div>
        <div
          v-else-if="records.length"
          class="grid grid-cols-1 gap-6 sm:grid-cols-2 lg:grid-cols-3"
        >
          <RouterLink
            v-for="p in records"
            :key="p.id"
            :to="`/projects/${p.id}`"
            class="block focus:outline-none focus-visible:ring-2 focus-visible:ring-emerald-400 focus-visible:ring-offset-2 dark:focus-visible:ring-offset-slate-950"
          >
            <ProjectCard :project="p" />
          </RouterLink>
        </div>
        <p v-else class="py-12 text-center text-slate-400 dark:text-slate-500">该分类下暂无项目。</p>

        <!-- 分页器 -->
        <nav
          v-if="!loading && totalPages > 1"
          class="mt-10 flex items-center justify-center gap-2"
          aria-label="分页"
        >
          <button
            type="button"
            class="rounded border border-slate-200 bg-white px-3 py-1 text-sm text-slate-600 transition hover:border-emerald-400 hover:text-emerald-600 disabled:cursor-not-allowed disabled:opacity-40 dark:border-slate-700 dark:bg-slate-800 dark:text-slate-300 dark:hover:border-emerald-500 dark:hover:text-emerald-400"
            :disabled="current <= 1"
            @click="setPage(current - 1)"
          >
            上一页
          </button>
          <button
            v-for="n in pageNumbers"
            :key="n"
            type="button"
            class="min-w-[2.25rem] rounded border px-3 py-1 text-sm transition"
            :class="
              n === current
                ? 'border-emerald-500 bg-emerald-500 text-white'
                : 'border-slate-200 bg-white text-slate-600 hover:border-emerald-400 hover:text-emerald-600 dark:border-slate-700 dark:bg-slate-800 dark:text-slate-300 dark:hover:border-emerald-500 dark:hover:text-emerald-400'
            "
            @click="setPage(n)"
          >
            {{ n }}
          </button>
          <button
            type="button"
            class="rounded border border-slate-200 bg-white px-3 py-1 text-sm text-slate-600 transition hover:border-emerald-400 hover:text-emerald-600 disabled:cursor-not-allowed disabled:opacity-40 dark:border-slate-700 dark:bg-slate-800 dark:text-slate-300 dark:hover:border-emerald-500 dark:hover:text-emerald-400"
            :disabled="current >= totalPages"
            @click="setPage(current + 1)"
          >
            下一页
          </button>
        </nav>
      </div>
    </section>
  </main>
</template>
