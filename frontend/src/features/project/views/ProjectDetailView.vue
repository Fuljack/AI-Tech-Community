<script setup lang="ts">
/**
 * 项目详情页 ProjectDetailView（Task-B006 / F03）
 *  - 顶部封面 / 标题 / 副标题 / 分类标签
 *  - 三段式技术栈可视化
 *  - 项目介绍（Markdown 渲染，MarkdownViewer 复用）
 *  - 截图 Gallery
 *  - 链接（GitHub / Demo / 博客）
 */
import { defineAsyncComponent, onMounted, ref } from 'vue'
import { useRoute, RouterLink } from 'vue-router'
import { fetchProjectDetail } from '@/shared/api/project'
import { applyDocumentTitle, cleanTextForMeta } from '@/shared/utils/seo'
import AppImage from '@/shared/components/AppImage.vue'
import type { ProjectDetail } from '@/types'

/**
 * 体积优化（Task-D017-4）：MarkdownViewer（markdown-it，约 283 KB）改为异步组件，
 * 封面/技术栈等同步内容先出，项目介绍渲染器按需加载；mounted 并行预取。
 */
const loadMarkdownViewer = () => import('@/shared/components/MarkdownViewer.vue')
const MarkdownViewer = defineAsyncComponent({ loader: loadMarkdownViewer, delay: 0 })

const route = useRoute()
const project = ref<ProjectDetail | null>(null)
const loading = ref(true)
const notFound = ref(false)

const hasLinks = (links: { github?: string; demo?: string; blog?: string }) =>
  Boolean(links.github) || Boolean(links.demo && links.demo !== '#') || Boolean(links.blog)

onMounted(async () => {
  void loadMarkdownViewer()
  const id = String(route.params.id ?? '')
  if (!id) {
    notFound.value = true
    loading.value = false
    return
  }
  try {
    const res = await fetchProjectDetail(id)
    project.value = res.data ?? null
    if (!project.value) {
      notFound.value = true
      applyDocumentTitle('项目不存在', '您访问的项目不存在或已下线。')
    } else {
      // SEO：数据到达后，用具体项目标题 / 副标题覆盖路由元信息的通用标题
      applyDocumentTitle(project.value.title, cleanTextForMeta(project.value.subtitle || project.value.description))
    }
  } catch {
    notFound.value = true
    applyDocumentTitle('项目不存在', '您访问的项目不存在或已下线。')
  } finally {
    loading.value = false
  }
})
</script>

<template>
  <main class="bg-white text-slate-900 dark:bg-slate-900 dark:text-slate-100">
    <!-- 加载态 -->
    <section v-if="loading" class="flex min-h-[50vh] items-center justify-center text-slate-400 dark:text-slate-500">
      加载中...
    </section>

    <!-- 不存在 -->
    <section v-else-if="notFound" class="flex min-h-[50vh] flex-col items-center justify-center gap-4">
      <p class="text-lg text-slate-500 dark:text-slate-400">项目不存在或已下线</p>
      <RouterLink to="/projects" class="text-sm text-emerald-600 hover:underline dark:text-emerald-400">
        ← 返回项目列表
      </RouterLink>
    </section>

    <template v-else-if="project">
      <!-- 头图 / 标题 -->
      <section class="bg-slate-900 text-slate-100 dark:bg-slate-950">
        <div class="mx-auto max-w-[1120px] px-6 py-16 sm:px-12 sm:py-20">
          <RouterLink to="/projects" class="inline-flex items-center text-xs text-emerald-400 hover:text-emerald-300">
            ← 项目列表
          </RouterLink>

          <div class="mt-6 flex flex-wrap items-center gap-3">
            <span
              v-if="project.category"
              class="rounded bg-emerald-500/20 px-2.5 py-1 text-xs font-semibold text-emerald-300"
            >
              {{ project.category }}
            </span>
            <span
              v-if="project.highlight === 1"
              class="rounded bg-amber-500/20 px-2.5 py-1 text-xs font-semibold text-amber-300"
            >
              首页推荐
            </span>
          </div>

          <h1 class="mt-4 text-3xl font-bold tracking-tight sm:text-5xl">
            {{ project.title }}
          </h1>
          <p v-if="project.subtitle" class="mt-3 max-w-2xl text-base text-slate-400 dark:text-slate-400 sm:text-lg">
            {{ project.subtitle }}
          </p>

          <!-- 项目封面（本轮修复：原来这里是纯深色块，project.cover 有值也不显示）
               无图或加载失败均显示占位并提示「可在管理后台上传」，不静默破图 -->
          <div class="mt-10 overflow-hidden rounded-xl border border-slate-700/60">
            <div class="aspect-[16/9] w-full sm:aspect-[21/9]">
              <AppImage
                :src="project.cover"
                :alt="project.title"
                placeholder="项目封面"
                error-text="封面加载失败"
                upload-hint
              />
            </div>
          </div>
        </div>
      </section>

      <!-- 技术栈 + 链接 -->
      <section class="bg-slate-50 dark:bg-slate-950">
        <div class="mx-auto max-w-[1120px] px-6 py-12 sm:px-12 sm:py-16">
          <h2 class="mb-6 text-sm font-semibold uppercase tracking-[0.18em] text-slate-500 dark:text-slate-400">
            技术栈
          </h2>

          <div v-if="project.techStack" class="grid grid-cols-1 gap-6 md:grid-cols-3">
            <div v-if="project.techStack.frontend?.length">
              <h3 class="mb-2 text-xs font-semibold uppercase tracking-wider text-emerald-600 dark:text-emerald-400">
                Frontend
              </h3>
              <div class="flex flex-wrap gap-1.5">
                <span
                  v-for="t in project.techStack.frontend"
                  :key="t"
                  class="rounded border border-emerald-200 bg-white px-2 py-0.5 text-xs text-emerald-700 dark:border-emerald-500/30 dark:bg-slate-800 dark:text-emerald-300"
                >
                  {{ t }}
                </span>
              </div>
            </div>
            <div v-if="project.techStack.backend?.length">
              <h3 class="mb-2 text-xs font-semibold uppercase tracking-wider text-sky-600 dark:text-sky-400">
                Backend
              </h3>
              <div class="flex flex-wrap gap-1.5">
                <span
                  v-for="t in project.techStack.backend"
                  :key="t"
                  class="rounded border border-sky-200 bg-white px-2 py-0.5 text-xs text-sky-700 dark:border-sky-500/30 dark:bg-slate-800 dark:text-sky-300"
                >
                  {{ t }}
                </span>
              </div>
            </div>
            <div v-if="project.techStack.ai?.length">
              <h3 class="mb-2 text-xs font-semibold uppercase tracking-wider text-violet-600 dark:text-violet-400">
                AI
              </h3>
              <div class="flex flex-wrap gap-1.5">
                <span
                  v-for="t in project.techStack.ai"
                  :key="t"
                  class="rounded border border-violet-200 bg-white px-2 py-0.5 text-xs text-violet-700 dark:border-violet-500/30 dark:bg-slate-800 dark:text-violet-300"
                >
                  {{ t }}
                </span>
              </div>
            </div>
          </div>

          <!-- 链接 -->
          <div v-if="project.links && hasLinks(project.links)" class="mt-10 flex flex-wrap gap-3">
            <a
              v-if="project.links.github"
              :href="project.links.github"
              target="_blank"
              rel="noreferrer"
              class="inline-flex items-center rounded-md bg-slate-900 px-4 py-2 text-sm font-semibold text-white transition hover:bg-slate-700 dark:bg-slate-100 dark:text-slate-900 dark:hover:bg-white"
            >
              GitHub ↗
            </a>
            <a
              v-if="project.links.demo && project.links.demo !== '#'"
              :href="project.links.demo"
              target="_blank"
              rel="noreferrer"
              class="inline-flex items-center rounded-md border border-slate-300 bg-white px-4 py-2 text-sm font-semibold text-slate-700 transition hover:border-emerald-400 hover:text-emerald-600 dark:border-slate-600 dark:bg-slate-800 dark:text-slate-200 dark:hover:border-emerald-500 dark:hover:text-emerald-400"
            >
              在线 Demo ↗
            </a>
            <RouterLink
              v-if="project.links.blog"
              :to="project.links.blog"
              class="inline-flex items-center rounded-md border border-slate-300 bg-white px-4 py-2 text-sm font-semibold text-slate-700 transition hover:border-emerald-400 hover:text-emerald-600 dark:border-slate-600 dark:bg-slate-800 dark:text-slate-200 dark:hover:border-emerald-500 dark:hover:text-emerald-400"
            >
              相关文章 →
            </RouterLink>
          </div>
        </div>
      </section>

      <!-- 项目介绍 Markdown -->
      <section class="bg-white dark:bg-slate-900">
        <div class="mx-auto max-w-[1120px] px-6 py-16 sm:px-12 sm:py-20">
          <h2 class="mb-6 text-sm font-semibold uppercase tracking-[0.18em] text-slate-500 dark:text-slate-400">
            项目介绍
          </h2>
          <MarkdownViewer v-if="project.description" :source="project.description" />
          <p v-else class="text-slate-400 dark:text-slate-500">暂无介绍。</p>
        </div>
      </section>

      <!-- 截图 Gallery -->
      <section v-if="project.gallery && project.gallery.length" class="bg-slate-50 dark:bg-slate-950">
        <div class="mx-auto max-w-[1120px] px-6 py-16 sm:px-12 sm:py-20">
          <h2 class="mb-6 text-sm font-semibold uppercase tracking-[0.18em] text-slate-500 dark:text-slate-400">
            截图
          </h2>
          <div class="grid grid-cols-1 gap-4 sm:grid-cols-2">
            <a
              v-for="(src, idx) in project.gallery"
              :key="idx"
              :href="src"
              target="_blank"
              rel="noreferrer"
              class="block overflow-hidden rounded-lg border border-slate-200 bg-white dark:border-slate-800 dark:bg-slate-800"
            >
              <div class="aspect-[16/10] w-full">
                <AppImage
                  :src="src"
                  :alt="`${project.title} 截图 ${idx + 1}`"
                  placeholder="项目截图"
                  error-text="截图加载失败"
                  upload-hint
                />
              </div>
            </a>
          </div>
        </div>
      </section>
    </template>
  </main>
</template>
