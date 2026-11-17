<script setup lang="ts">
/**
 * 博客列表页 ArticlesView（Task-B007 / F04）
 *  - 顶部 Banner（标题 + 简介）
 *  - 搜索框 + 分类筛选 + 标签筛选
 *  - 文章卡片网格 + 分页器
 *  - 卡片点击跳 /blog/:idOrSlug
 */
import { computed } from 'vue'
import { RouterLink } from 'vue-router'
import SectionHeader from '@/shared/components/SectionHeader.vue'
import ArticleCard from '@/shared/components/ArticleCard.vue'
import { useArticlesData } from '@/features/article/composables/useArticlesData'

const CATEGORIES = [
  { value: '', label: '全部' },
  { value: 'Frontend', label: 'Frontend' },
  { value: 'Backend', label: 'Backend' },
  { value: 'AI', label: 'AI' },
  { value: 'MiniProgram', label: '小程序' },
]

const TAGS = [
  { value: '', label: '全部标签' },
  { value: 'Vue3', label: 'Vue3' },
  { value: 'TypeScript', label: 'TypeScript' },
  { value: 'Spring Boot', label: 'Spring Boot' },
  { value: 'LLM', label: 'LLM' },
  { value: 'RAG', label: 'RAG' },
  { value: 'Prompt', label: 'Prompt' },
]

const {
  category,
  tag,
  keyword,
  current,
  size,
  records,
  total,
  loading,
  setCategory,
  setTag,
  setKeyword,
  setPage,
} = useArticlesData({ pageSize: 10 })

const totalPages = computed(() => Math.max(1, Math.ceil(total.value / size.value)))
const pageNumbers = computed(() => Array.from({ length: totalPages.value }, (_, i) => i + 1))

const onSearch = (e: Event) => {
  const v = (e.target as HTMLInputElement).value
  setKeyword(v)
}
</script>

<template>
  <main class="bg-white text-slate-900 dark:bg-slate-900 dark:text-slate-100">
    <!-- Banner -->
    <section class="bg-slate-900 text-slate-100 dark:bg-slate-950">
      <div class="mx-auto max-w-[1120px] px-6 py-20 sm:px-12 sm:py-28">
        <p class="mb-3 text-sm font-semibold uppercase tracking-[0.18em] text-emerald-400">
          Blog
        </p>
        <h1 class="text-4xl font-bold tracking-tight sm:text-5xl">博客文章</h1>
        <p class="mt-4 max-w-2xl text-base text-slate-400 dark:text-slate-400 sm:text-lg">
          记录项目经验、技术踩坑与产品思考。点击卡片可阅读全文、代码示例与延伸链接。
        </p>
      </div>
    </section>

    <!-- 列表 -->
    <section class="bg-slate-50 dark:bg-slate-950">
      <div class="mx-auto max-w-[1120px] px-6 py-16 sm:px-12 sm:py-20">
        <SectionHeader
          index="01."
          title="所有文章"
          :caption="`共 ${total} 篇 · 当前分类：${category || '全部'} · 标签：${tag || '全部'}`"
        />

        <!-- 搜索 + 分类 + 标签 -->
        <div class="mb-8 flex flex-col gap-4">
          <div class="flex flex-wrap items-center gap-2">
            <input
              type="search"
              :value="keyword"
              @input="onSearch"
              placeholder="搜索标题 / 摘要 / 标签…"
              class="w-full flex-1 min-w-[200px] rounded-md border border-slate-200 bg-white px-3 py-2 text-sm text-slate-700 placeholder:text-slate-400 focus:border-emerald-400 focus:outline-none focus:ring-2 focus:ring-emerald-200 dark:border-slate-700 dark:bg-slate-800 dark:text-slate-100 dark:placeholder:text-slate-500 dark:focus:border-emerald-500 dark:focus:ring-emerald-500/30"
            />
            <RouterLink
              to="/search"
              class="inline-flex items-center gap-1.5 rounded-md border border-slate-200 bg-white px-3 py-2 text-sm text-slate-600 transition hover:border-emerald-400 hover:text-emerald-600 dark:border-slate-700 dark:bg-slate-800 dark:text-slate-300 dark:hover:border-emerald-500 dark:hover:text-emerald-400"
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
          <div class="flex flex-wrap gap-2">
            <span class="text-xs font-semibold uppercase tracking-wider text-slate-500 self-center dark:text-slate-400">
              分类
            </span>
            <button
              v-for="c in CATEGORIES"
              :key="c.value || 'all'"
              type="button"
              class="rounded-full border px-3 py-1 text-xs transition"
              :class="
                category === c.value
                  ? 'border-emerald-500 bg-emerald-500 text-white'
                  : 'border-slate-200 bg-white text-slate-600 hover:border-emerald-400 hover:text-emerald-600 dark:border-slate-700 dark:bg-slate-800 dark:text-slate-300 dark:hover:border-emerald-500 dark:hover:text-emerald-400'
              "
              @click="setCategory(c.value)"
            >
              {{ c.label }}
            </button>
          </div>
          <div class="flex flex-wrap gap-2">
            <span class="text-xs font-semibold uppercase tracking-wider text-slate-500 self-center dark:text-slate-400">
              标签
            </span>
            <button
              v-for="t in TAGS"
              :key="t.value || 'all'"
              type="button"
              class="rounded-full border px-3 py-1 text-xs transition"
              :class="
                tag === t.value
                  ? 'border-sky-500 bg-sky-500 text-white'
                  : 'border-slate-200 bg-white text-slate-600 hover:border-sky-400 hover:text-sky-600 dark:border-slate-700 dark:bg-slate-800 dark:text-slate-300 dark:hover:border-sky-400 dark:hover:text-sky-300'
              "
              @click="setTag(t.value)"
            >
              {{ t.label }}
            </button>
          </div>
        </div>

        <!-- 网格 -->
        <div v-if="loading" class="py-12 text-center text-slate-400 dark:text-slate-500">加载中...</div>
        <div
          v-else-if="records.length"
          class="grid grid-cols-1 gap-6 sm:grid-cols-2 lg:grid-cols-3"
        >
          <RouterLink
            v-for="a in records"
            :key="a.id"
            :to="`/blog/${a.slug || a.id}`"
            class="block focus:outline-none focus-visible:ring-2 focus-visible:ring-emerald-400 focus-visible:ring-offset-2 dark:focus-visible:ring-offset-slate-950"
          >
            <ArticleCard :article="a" />
          </RouterLink>
        </div>
        <p v-else class="py-12 text-center text-slate-400 dark:text-slate-500">该筛选条件下暂无文章。</p>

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
