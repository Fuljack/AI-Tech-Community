<script setup lang="ts">
/**
 * 文章卡片（最新文章列表用）
 *
 * 封面渲染说明（本轮修复）：此前 ArticleListVO.cover 已由后端返回，
 * 但本组件从未渲染，导致管理端设置的文章封面在前台完全不可见。
 * 现补充 16:9 封面区，统一走 AppImage：无图或加载失败均显示占位并提示
 * 「可在管理后台上传」，不允许静默破图。
 */
import AppImage from '@/shared/components/AppImage.vue'
import type { Article } from '@/types'

defineProps<{
  article: Article
}>()

const formatDate = (d?: string) => (d ? d.slice(0, 10) : '')
</script>

<template>
  <article
    class="group flex h-full flex-col overflow-hidden rounded-lg border border-slate-200 bg-white transition hover:-translate-y-0.5 hover:shadow-[0_4px_12px_rgba(15,23,42,0.08)] dark:border-slate-800 dark:bg-slate-800 dark:hover:shadow-[0_4px_12px_rgba(0,0,0,0.35)]"
  >
    <!-- 文章封面（16:9） -->
    <div class="aspect-[16/9] w-full overflow-hidden bg-slate-100 dark:bg-slate-700">
      <div class="h-full w-full transition duration-300 group-hover:scale-[1.03]">
        <AppImage :src="article.cover" :alt="article.title" placeholder="文章封面" upload-hint />
      </div>
    </div>

    <div class="flex flex-1 flex-col p-6">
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
    </div>
  </article>
</template>
