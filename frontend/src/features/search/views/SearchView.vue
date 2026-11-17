<script setup lang="ts">
/**
 * 搜索结果页 SearchView（Task-C013 / F10 / M7）
 *  - 顶部大号搜索框（防抖 300ms）
 *  - 结果按「项目 / 文章」分组展示
 *  - 标题 / 摘要中的关键字高亮
 *  - 关键字写入 URL query（?q=xxx），可分享 / 前进后退
 */
import { computed, ref, watch } from 'vue'
import { useRoute, useRouter, RouterLink } from 'vue-router'
import SearchBar from '@/features/search/components/SearchBar.vue'
import HighlightText from '@/features/search/components/HighlightText.vue'
import SectionHeader from '@/shared/components/SectionHeader.vue'
import { useSearchData } from '@/features/search/composables/useSearchData'

const route = useRoute()
const router = useRouter()

const { keyword, projects, articles, projectTotal, articleTotal, loading } = useSearchData({
  initialKeyword: String(route.query.q ?? ''),
})

// 输入框的值（用户还没按回车、debounce 还没到时的即时值）
const inputValue = ref(String(route.query.q ?? ''))

watch(
  () => route.query.q,
  (q) => {
    const next = String(q ?? '')
    inputValue.value = next
    keyword.value = next
  },
)

/** 防抖结束后触发：写回 URL + 触发查询 */
const onSearch = (value: string) => {
  keyword.value = value
  router.replace({
    path: '/search',
    query: value ? { q: value } : {},
  })
}

const trimmed = computed(() => keyword.value.trim())
const hasKeyword = computed(() => trimmed.value.length > 0)
const totalCount = computed(() => projectTotal.value + articleTotal.value)

const formatDate = (d?: string) => (d ? d.slice(0, 10) : '')
</script>

<template>
  <main class="bg-white text-slate-900 dark:bg-slate-900 dark:text-slate-100">
    <!-- Banner + 搜索框 -->
    <section class="bg-slate-900 text-slate-100 dark:bg-slate-950">
      <div class="mx-auto max-w-[1120px] px-6 py-16 sm:px-12 sm:py-24">
        <p class="mb-3 text-sm font-semibold uppercase tracking-[0.18em] text-emerald-400">
          Search
        </p>
        <h1 class="text-4xl font-bold tracking-tight sm:text-5xl">全站搜索</h1>
        <p class="mt-4 max-w-2xl text-base text-slate-400 dark:text-slate-400 sm:text-lg">
          一次搜索，跨项目与文章查找内容。
        </p>

        <div class="mt-8 max-w-2xl">
          <SearchBar v-model="inputValue" size="lg" @search="onSearch" />
        </div>
      </div>
    </section>

    <!-- 结果 -->
    <section class="bg-slate-50 dark:bg-slate-950">
      <div class="mx-auto max-w-[1120px] px-6 py-16 sm:px-12 sm:py-20">
        <!-- 未输入关键字 -->
        <div v-if="!hasKeyword" class="py-12 text-center">
          <p class="text-lg text-slate-500 dark:text-slate-400">输入关键字开始搜索</p>
          <p class="mt-2 text-sm text-slate-400 dark:text-slate-500">支持项目标题 / 描述、 文章标题 / 摘要 / 标签</p>
        </div>

        <!-- 加载中 -->
        <div v-else-if="loading" class="py-12 text-center text-slate-400 dark:text-slate-500">搜索中...</div>

        <!-- 无结果 -->
        <div v-else-if="totalCount === 0" class="py-12 text-center">
          <p class="text-lg text-slate-500 dark:text-slate-400">没有找到与「{{ trimmed }}」相关的内容</p>
          <p class="mt-2 text-sm text-slate-400 dark:text-slate-500">换个关键字试试，或浏览
            <RouterLink to="/projects" class="text-emerald-600 hover:underline dark:text-emerald-400">项目列表</RouterLink>
            /
            <RouterLink to="/blog" class="text-emerald-600 hover:underline dark:text-emerald-400">文章列表</RouterLink>
          </p>
        </div>

        <!-- 有结果 -->
        <template v-else>
          <SectionHeader
            index="01."
            title="搜索结果"
            :caption="`「${trimmed}」共命中 ${totalCount} 条：项目 ${projectTotal} 个 · 文章 ${articleTotal} 篇`"
          />

          <!-- 分组：项目 -->
          <section v-if="projects.length" class="mb-16">
            <h2 class="mb-6 flex items-center gap-3 text-xl font-bold tracking-tight text-slate-900 dark:text-slate-100">
              <span class="rounded bg-emerald-50 px-2.5 py-1 text-sm font-semibold text-emerald-700 dark:bg-emerald-500/15 dark:text-emerald-300">
                项目
              </span>
              <span class="text-sm font-normal text-slate-400 dark:text-slate-500">{{ projectTotal }} 个</span>
            </h2>

            <div class="grid grid-cols-1 gap-4 sm:grid-cols-2">
              <RouterLink
                v-for="p in projects"
                :key="p.id"
                :to="`/projects/${p.id}`"
                class="group block rounded-lg border border-slate-200 bg-white p-5 transition hover:-translate-y-0.5 hover:shadow-[0_4px_12px_rgba(15,23,42,0.08)] focus:outline-none focus-visible:ring-2 focus-visible:ring-emerald-400 focus-visible:ring-offset-2 dark:border-slate-800 dark:bg-slate-800 dark:hover:shadow-[0_4px_12px_rgba(0,0,0,0.35)] dark:focus-visible:ring-offset-slate-950"
              >
                <div class="mb-2 flex items-center gap-2 text-xs">
                  <span
                    v-if="p.category"
                    class="rounded bg-slate-100 px-2 py-0.5 font-semibold text-slate-600 dark:bg-slate-700 dark:text-slate-300"
                  >
                    {{ p.category }}
                  </span>
                  <span v-if="p.highlight === 1" class="text-amber-600 dark:text-amber-400">★ 首页推荐</span>
                </div>

                <h3 class="text-lg font-semibold text-slate-900 group-hover:text-emerald-600 dark:text-slate-100 dark:group-hover:text-emerald-400">
                  <HighlightText :text="p.title" :keyword="trimmed" />
                </h3>
                <p v-if="p.subtitle" class="mt-1 text-sm text-slate-500 dark:text-slate-400">
                  <HighlightText :text="p.subtitle" :keyword="trimmed" />
                </p>

                <div
                  v-if="p.techStack && (p.techStack.frontend.length || p.techStack.backend.length || p.techStack.ai.length)"
                  class="mt-4 flex flex-wrap gap-1.5"
                >
                  <span
                    v-for="t in [
                      ...p.techStack.frontend,
                      ...p.techStack.backend,
                      ...p.techStack.ai,
                    ].slice(0, 5)"
                    :key="t"
                    class="rounded border border-slate-200 bg-slate-50 px-2 py-0.5 text-xs text-slate-600 dark:border-slate-700 dark:bg-slate-700/60 dark:text-slate-300"
                  >
                    {{ t }}
                  </span>
                </div>
              </RouterLink>
            </div>
          </section>

          <!-- 分组：文章 -->
          <section v-if="articles.length">
            <h2 class="mb-6 flex items-center gap-3 text-xl font-bold tracking-tight text-slate-900 dark:text-slate-100">
              <span class="rounded bg-sky-50 px-2.5 py-1 text-sm font-semibold text-sky-700 dark:bg-sky-500/15 dark:text-sky-300">
                文章
              </span>
              <span class="text-sm font-normal text-slate-400 dark:text-slate-500">{{ articleTotal }} 篇</span>
            </h2>

            <div class="grid grid-cols-1 gap-4 sm:grid-cols-2">
              <RouterLink
                v-for="a in articles"
                :key="a.id"
                :to="`/blog/${a.slug || a.id}`"
                class="group block rounded-lg border border-slate-200 bg-white p-5 transition hover:-translate-y-0.5 hover:shadow-[0_4px_12px_rgba(15,23,42,0.08)] focus:outline-none focus-visible:ring-2 focus-visible:ring-emerald-400 focus-visible:ring-offset-2 dark:border-slate-800 dark:bg-slate-800 dark:hover:shadow-[0_4px_12px_rgba(0,0,0,0.35)] dark:focus-visible:ring-offset-slate-950"
              >
                <div class="mb-2 flex items-center gap-2 text-xs">
                  <span
                    v-if="a.category"
                    class="rounded bg-emerald-50 px-2 py-0.5 font-semibold text-emerald-700 dark:bg-emerald-500/15 dark:text-emerald-300"
                  >
                    {{ a.category }}
                  </span>
                  <span class="text-slate-400 dark:text-slate-500">{{ formatDate(a.createTime) }}</span>
                  <span v-if="a.readingTime" class="text-slate-400 dark:text-slate-500">· {{ a.readingTime }} min</span>
                </div>

                <h3 class="text-lg font-semibold text-slate-900 group-hover:text-emerald-600 dark:text-slate-100 dark:group-hover:text-emerald-400">
                  <HighlightText :text="a.title" :keyword="trimmed" />
                </h3>
                <p v-if="a.summary" class="mt-2 line-clamp-2 text-sm text-slate-500 dark:text-slate-400">
                  <HighlightText :text="a.summary" :keyword="trimmed" />
                </p>

                <div v-if="a.tags?.length" class="mt-4 flex flex-wrap gap-1.5">
                  <span
                    v-for="t in a.tags"
                    :key="t"
                    class="rounded border border-slate-200 bg-slate-50 px-2 py-0.5 text-xs text-slate-600 dark:border-slate-700 dark:bg-slate-700/60 dark:text-slate-300"
                  >
                    <HighlightText :text="t" :keyword="trimmed" />
                  </span>
                </div>
              </RouterLink>
            </div>
          </section>
        </template>
      </div>
    </section>
  </main>
</template>
