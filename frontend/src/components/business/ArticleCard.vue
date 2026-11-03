<script setup lang="ts">
/**
 * 文章卡片（最新文章列表用）
 */
import type { Article } from '@/types'

defineProps<{
  article: Article
}>()

const formatDate = (d?: string) => (d ? d.slice(0, 10) : '')
</script>

<template>
  <article
    class="group flex h-full flex-col rounded-lg border border-slate-200 bg-white p-6 transition hover:-translate-y-0.5 hover:shadow-[0_4px_12px_rgba(15,23,42,0.08)] dark:border-slate-800 dark:bg-slate-800 dark:hover:shadow-[0_4px_12px_rgba(0,0,0,0.35)]"
  >
    <div class="mb-3 flex items-center gap-2 text-xs">
      <span
        v-if="article.category"
        class="rounded bg-emerald-50 px-2 py-0.5 font-semibold text-emerald-700 dark:bg-emerald-500/15 dark:text-emerald-300"
      >
        {{ article.category }}
      </span>
      <span class="text-slate-400 dark:text-slate-500">·</span>
      <span class="text-slate-400 dark:text-slate-500">{{ formatDate(article.createTime) }}</span>
      <span v-if="article.readingTime" class="text-slate-400 dark:text-slate-500">
        · {{ article.readingTime }} min
      </span>
      <span v-if="typeof article.viewCount === 'number'" class="text-slate-400 dark:text-slate-500">
        · {{ article.viewCount }} views
      </span>
    </div>

    <h3 class="text-lg font-semibold text-slate-900 group-hover:text-emerald-600 dark:text-slate-100 dark:group-hover:text-emerald-400">
      {{ article.title }}
    </h3>
    <p v-if="article.summary" class="mt-2 line-clamp-2 text-sm text-slate-500 dark:text-slate-400">
      {{ article.summary }}
    </p>

    <div v-if="article.tags?.length" class="mt-4 flex flex-wrap gap-1.5">
      <span
        v-for="t in article.tags"
        :key="t"
        class="rounded border border-slate-200 bg-slate-50 px-2 py-0.5 text-xs text-slate-600 dark:border-slate-700 dark:bg-slate-700/60 dark:text-slate-300"
      >
        {{ t }}
      </span>
    </div>
  </article>
</template>
