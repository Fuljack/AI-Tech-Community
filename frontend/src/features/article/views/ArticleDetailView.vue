<script setup lang="ts">
/**
 * 文章详情页 ArticleDetailView（Task-B007 / F04）
 *  - 顶部头图 / 标题 / 元信息（分类 / 标签 / 发布时间 / 阅读时长 / 浏览量）
 *  - 阅读进度条（顶部 fixed，@vueuse/core useScroll）
 *  - 两栏布局：Markdown 正文 + ArticleTOC 滚动联动高亮
 *  - AI 摘要区（ai_summary）
 *  - 返回列表链接
 */
import { computed, defineAsyncComponent, onMounted, ref } from 'vue'
import { useRoute, RouterLink } from 'vue-router'
import { useScroll } from '@vueuse/core'
import { fetchArticleDetail } from '@/shared/api/article'
import { applyDocumentTitle, cleanTextForMeta } from '@/shared/utils/seo'
import type { TocItem } from '@/shared/components/MarkdownViewer.vue'
import ArticleTOC from '@/features/article/components/ArticleTOC.vue'
import AppImage from '@/shared/components/AppImage.vue'
import MessageBoard from '@/shared/components/MessageBoard.vue'
import type { ArticleDetail } from '@/types'

/**
 * 体积优化（Task-D017-4）：MarkdownViewer（markdown-it，约 283 KB）改为异步组件，
 * 文章头图/标题/接口数据先出，正文渲染器按需加载；mounted 并行预取。
 */
const loadMarkdownViewer = () => import('@/shared/components/MarkdownViewer.vue')
const MarkdownViewer = defineAsyncComponent({ loader: loadMarkdownViewer, delay: 0 })

const route = useRoute()
const article = ref<ArticleDetail | null>(null)
const headings = ref<TocItem[]>([])
const loading = ref(true)
const notFound = ref(false)

const formatDate = (d?: string) => (d ? d.slice(0, 10) : '')

// 阅读进度条
const { y: scrollY } = useScroll(typeof window !== 'undefined' ? window : null)
const docHeight = computed(() => {
  if (typeof document === 'undefined') return 0
  return Math.max(
    1,
    document.documentElement.scrollHeight - window.innerHeight,
  )
})
const progress = computed(() => {
  if (!docHeight.value) return 0
  return Math.min(100, Math.max(0, (scrollY.value / docHeight.value) * 100))
})

onMounted(async () => {
  void loadMarkdownViewer()
  const idOrSlug = String(route.params.idOrSlug ?? '')
  if (!idOrSlug) {
    notFound.value = true
    loading.value = false
    return
  }
  try {
    const res = await fetchArticleDetail(idOrSlug)
    article.value = res.data ?? null
    if (!article.value) {
      notFound.value = true
      applyDocumentTitle('文章不存在', '您访问的文章不存在或已下线。')
    } else {
      // SEO：数据到达后，用具体文章标题 / 摘要覆盖路由元信息的通用标题
      applyDocumentTitle(
        article.value.title,
        cleanTextForMeta(article.value.summary || article.value.aiSummary || article.value.content),
      )
    }
  } catch {
    notFound.value = true
    applyDocumentTitle('文章不存在', '您访问的文章不存在或已下线。')
  } finally {
    loading.value = false
  }
})

// MarkdownViewer 通过 update:headings 事件把 headings 传出来
function onHeadingsUpdate(h: TocItem[]) {
  headings.value = h
}
</script>

<template>
  <main class="bg-white text-slate-900 dark:bg-slate-900 dark:text-slate-100">
    <!-- 阅读进度条 -->
    <div
      class="fixed left-0 top-0 z-50 h-[3px] bg-emerald-500 transition-[width] duration-150 ease-out"
      :style="{ width: progress + '%' }"
    />

    <!-- 加载态 -->
    <section v-if="loading" class="flex min-h-[50vh] items-center justify-center text-slate-400 dark:text-slate-500">
      加载中...
    </section>

    <!-- 不存在 -->
    <section v-else-if="notFound" class="flex min-h-[50vh] flex-col items-center justify-center gap-4">
      <p class="text-lg text-slate-500 dark:text-slate-400">文章不存在或已下线</p>
      <RouterLink to="/blog" class="text-sm text-emerald-600 hover:underline dark:text-emerald-400">
        ← 返回文章列表
      </RouterLink>
    </section>

    <template v-else-if="article">
      <!-- 头图 / 标题 -->
      <section class="bg-slate-900 text-slate-100 dark:bg-slate-950">
        <div class="mx-auto max-w-[1120px] px-6 py-16 sm:px-12 sm:py-20">
          <RouterLink to="/blog" class="inline-flex items-center text-xs text-emerald-400 hover:text-emerald-300">
            ← 文章列表
          </RouterLink>

          <div class="mt-6 flex flex-wrap items-center gap-3 text-xs">
            <span
              v-if="article.category"
              class="rounded bg-emerald-500/20 px-2.5 py-1 font-semibold text-emerald-300"
            >
              {{ article.category }}
            </span>
            <span class="text-slate-400">{{ formatDate(article.createTime) }}</span>
            <span v-if="article.readingTime" class="text-slate-400">
              · {{ article.readingTime }} min read
            </span>
            <span v-if="typeof article.viewCount === 'number'" class="text-slate-400">
              · {{ article.viewCount }} views
            </span>
          </div>

          <h1 class="mt-4 text-3xl font-bold tracking-tight sm:text-5xl">
            {{ article.title }}
          </h1>
          <p v-if="article.summary" class="mt-3 max-w-2xl text-base text-slate-400 dark:text-slate-400 sm:text-lg">
            {{ article.summary }}
          </p>

          <div v-if="article.tags?.length" class="mt-6 flex flex-wrap gap-1.5">
            <span
              v-for="t in article.tags"
              :key="t"
              class="rounded border border-emerald-400/30 bg-emerald-500/10 px-2 py-0.5 text-xs text-emerald-200"
            >
              {{ t }}
            </span>
          </div>

          <!-- 文章封面（本轮补充：此前 ArticleDetailVO.cover 有值但从未渲染）
               无图或加载失败均显示占位并提示「可在管理后台上传」，不静默破图 -->
          <div class="mt-10 overflow-hidden rounded-xl border border-slate-700/60">
            <div class="aspect-[16/9] w-full sm:aspect-[21/9]">
              <AppImage
                :src="article.cover"
                :alt="article.title"
                placeholder="文章封面"
                error-text="封面加载失败"
                upload-hint
              />
            </div>
          </div>
        </div>
      </section>

      <!-- 两栏：Markdown + TOC -->
      <section class="bg-white dark:bg-slate-900">
        <div class="mx-auto flex max-w-[1120px] flex-col gap-8 px-6 py-16 sm:px-12 sm:py-20 lg:flex-row">
          <div class="min-w-0 flex-1">
            <MarkdownViewer
              v-if="article.content"
              :source="article.content"
              @update:headings="onHeadingsUpdate"
            />
            <p v-else class="text-slate-400 dark:text-slate-500">正文为空。</p>
          </div>
          <div class="hidden w-56 shrink-0 lg:block">
            <div class="sticky top-24">
              <ArticleTOC :headings="headings" />
            </div>
          </div>
        </div>
      </section>

      <!-- AI 摘要 -->
      <section v-if="article.aiSummary" class="bg-slate-50 dark:bg-slate-950">
        <div class="mx-auto max-w-[1120px] px-6 py-12 sm:px-12 sm:py-16">
          <h2 class="mb-4 text-sm font-semibold uppercase tracking-[0.18em] text-violet-600 dark:text-violet-400">
            AI 摘要
          </h2>
          <div class="rounded-lg border border-violet-100 bg-white p-5 text-sm leading-relaxed text-slate-700 dark:border-violet-500/30 dark:bg-slate-800 dark:text-slate-300">
            {{ article.aiSummary }}
          </div>
        </div>
      </section>

      <!-- 留言板 -->
      <section v-if="article.id" class="bg-slate-50 dark:bg-slate-950">
        <div class="mx-auto max-w-[1120px] px-6 py-16 sm:px-12 sm:py-20">
          <MessageBoard target-type="article" :target-id="article.id" />
        </div>
      </section>

      <!-- Footer 区 -->
      <section class="bg-white dark:bg-slate-900">
        <div class="mx-auto max-w-[1120px] px-6 py-10 sm:px-12">
          <RouterLink to="/blog" class="text-sm text-emerald-600 hover:underline dark:text-emerald-400">
            ← 返回文章列表
          </RouterLink>
        </div>
      </section>
    </template>
  </main>
</template>
