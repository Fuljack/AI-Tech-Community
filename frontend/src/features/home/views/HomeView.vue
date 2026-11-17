<script setup lang="ts">
/**
 * 首页 HomeView（Task-B004 / F01）
 *  Section 节奏：Hero(深) → About(浅灰) → Skills(白) → Projects(浅灰) → Articles(白) → Messages(浅灰) → Contact(深)
 *  参考 UI_DESIGN.md § 页面结构。
 */
import { defineAsyncComponent, onBeforeUnmount, onMounted, ref } from 'vue'
import Hero from '@/features/home/components/Hero.vue'
import SkillCloud from '@/features/home/components/SkillCloud.vue'
import ProjectCard from '@/shared/components/ProjectCard.vue'
import ArticleCard from '@/shared/components/ArticleCard.vue'
import SectionHeader from '@/shared/components/SectionHeader.vue'
import MessageBoard from '@/shared/components/MessageBoard.vue'
import { useHomeData } from '@/features/home/composables/useHomeData'

const { profile, projects, articles, loading, stacks, load } = useHomeData()
onMounted(load)

/**
 * 「关于我」段原属 /about 页面（Task-D019 合并进首页单页叙事）。
 * MarkdownViewer（markdown-it，约 283 KB）保持异步：首屏不加载，
 * 滚动接近该段（rootMargin 300px）时才渲染，避免拉高首屏体积。
 */
const MarkdownViewer = defineAsyncComponent(() => import('@/shared/components/MarkdownViewer.vue'))
const aboutAnchor = ref<HTMLElement | null>(null)
const aboutVisible = ref(false)
let aboutObserver: IntersectionObserver | null = null

onMounted(() => {
  if (!aboutAnchor.value) return
  aboutObserver = new IntersectionObserver(
    (entries) => {
      if (entries.some((e) => e.isIntersecting)) {
        aboutVisible.value = true
        aboutObserver?.disconnect()
      }
    },
    { rootMargin: '300px' },
  )
  aboutObserver.observe(aboutAnchor.value)
})
onBeforeUnmount(() => aboutObserver?.disconnect())

const fallbackAbout = `# 关于我

一名 **全栈 / AI 应用开发者**，热爱把零散的想法变成可演示的产品。

## 我在做什么

- 用 Vue3 + TypeScript 构建体验流畅的前端
- 用 Spring Boot + SQLite / Redis 搭可靠的后端
- 用 LLM + RAG 给作品集加上 AI 差异化

## 我的工作流

1. 拿到需求先拆任务
2. 前端 / 后端 **同步推进**
3. 用 Docker Compose 一键拉起
4. 录制 GIF 写进 README，方便面试讲解
`
</script>

<template>
  <main class="bg-white text-slate-900 dark:bg-slate-900 dark:text-slate-100">
    <!-- Hero · 深色 -->
    <Hero v-if="profile" :profile="profile" />
    <section v-else class="flex min-h-[50vh] items-center justify-center bg-slate-900 text-slate-400 dark:bg-slate-950">
      Loading...
    </section>

    <!-- Section 01 · 关于我（浅灰）· 原 /about 内容合并（Task-D019） -->
    <section id="about" ref="aboutAnchor" class="scroll-mt-4 bg-slate-50 dark:bg-slate-950">
      <div class="mx-auto max-w-[1120px] px-6 py-24 sm:px-12 sm:py-32">
        <SectionHeader
          index="01."
          title="关于我"
          caption="我是谁、在做什么、习惯怎么把事做完。"
        />
        <div class="grid grid-cols-1 gap-10 lg:grid-cols-[minmax(0,1fr)_260px] lg:gap-16">
          <div class="min-w-0">
            <MarkdownViewer
              v-if="aboutVisible"
              :source="profile?.about || fallbackAbout"
            />
            <p v-else class="text-sm text-slate-400 dark:text-slate-500">继续向下滚动加载正文…</p>
          </div>
          <aside v-if="profile?.focus?.length" class="lg:pt-2">
            <p class="text-xs font-medium uppercase tracking-[0.16em] text-slate-400 dark:text-slate-500">
              关注方向
            </p>
            <ul class="mt-4 flex flex-wrap gap-2 lg:flex-col lg:items-start">
              <li
                v-for="f in profile.focus"
                :key="f"
                class="rounded-full border border-slate-200 px-3 py-1 text-xs text-slate-600 dark:border-slate-700 dark:text-slate-300"
              >
                {{ f }}
              </li>
            </ul>
          </aside>
        </div>
      </div>
    </section>

    <!-- Section 02 · 技术能力（白色） -->
    <section id="skills" class="bg-white dark:bg-slate-900">
      <div class="mx-auto max-w-[1120px] px-6 py-24 sm:px-12 sm:py-32">
        <SectionHeader
          index="02."
          title="技术能力"
          caption="围绕 Vue3 全栈 + AI 应用这条主线，长期投入的技术方向。"
        />
        <SkillCloud
          v-if="!loading || profile"
          :stacks="stacks()"
        />
      </div>
    </section>

    <!-- Section 03 · 亮点项目（浅灰） -->
    <section id="projects" class="bg-slate-50 dark:bg-slate-950">
      <div class="mx-auto max-w-[1120px] px-6 py-24 sm:px-12 sm:py-32">
        <SectionHeader
          index="03."
          title="亮点项目"
          caption="一些能完整讲清楚的、能上线 / 可演示的项目。"
        />
        <div
          v-if="projects.length"
          class="grid grid-cols-1 gap-6 sm:grid-cols-2 lg:grid-cols-3"
        >
          <ProjectCard
            v-for="p in projects"
            :key="p.id"
            :project="p"
          />
        </div>
        <p v-else class="text-slate-400 dark:text-slate-500">暂无项目。</p>
      </div>
    </section>

    <!-- Section 04 · 最新文章（白色） -->
    <section id="articles" class="bg-white dark:bg-slate-900">
      <div class="mx-auto max-w-[1120px] px-6 py-24 sm:px-12 sm:py-32">
        <SectionHeader
          index="04."
          title="最新文章"
          caption="记录项目经验、技术踩坑与产品思考。"
        />
        <div
          v-if="articles.length"
          class="grid grid-cols-1 gap-6 sm:grid-cols-2"
        >
          <RouterLink
            v-for="a in articles"
            :key="a.id"
            :to="`/blog/${a.slug || a.id}`"
            class="block focus:outline-none focus-visible:ring-2 focus-visible:ring-emerald-400 focus-visible:ring-offset-2 dark:focus-visible:ring-offset-slate-900"
          >
            <ArticleCard :article="a" />
          </RouterLink>
        </div>
        <p v-else class="text-slate-400 dark:text-slate-500">暂无文章。</p>

        <div v-if="articles.length" class="mt-8 text-right">
          <RouterLink to="/blog" class="text-sm text-emerald-600 hover:underline dark:text-emerald-400">
            查看全部文章 →
          </RouterLink>
        </div>
      </div>
    </section>

    <!-- Section 05 · 留言板（浅灰） -->
    <section id="messages" class="bg-slate-50 dark:bg-slate-950">
      <div class="mx-auto max-w-[1120px] px-6 py-24 sm:px-12 sm:py-32">
        <SectionHeader
          index="05."
          title="留言板"
          caption="有任何想法、建议或合作意向，都可以直接留言，我会尽快回复。"
        />
        <MessageBoard target-type="home" />
      </div>
    </section>

    <!-- Section 06 · 联系方式 / CTA（深色） -->
    <section v-if="profile" id="contact" class="bg-slate-900 text-slate-200 dark:bg-slate-950">
      <div class="mx-auto max-w-[1120px] px-6 py-24 text-center sm:px-12 sm:py-32">
        <p class="mb-3 text-sm font-semibold uppercase tracking-[0.18em] text-emerald-400">
          06.
        </p>
        <h2 class="text-3xl font-bold tracking-tight text-white sm:text-4xl">
          想聊聊？
        </h2>
        <p class="mx-auto mt-4 max-w-xl text-slate-400 dark:text-slate-400">
          欢迎通过下方方式联系，或者直接在站内留言。
        </p>

        <div class="mt-10 flex flex-wrap items-center justify-center gap-3">
          <a
            v-if="profile.email"
            :href="`mailto:${profile.email}`"
            class="inline-flex items-center rounded-md bg-emerald-500 px-5 py-3 text-sm font-semibold text-white transition hover:bg-emerald-600"
          >
            {{ profile.email }}
          </a>
          <a
            v-if="profile.github"
            :href="profile.github"
            target="_blank"
            rel="noreferrer"
            class="inline-flex items-center rounded-md border border-slate-600 px-5 py-3 text-sm font-semibold text-slate-200 transition hover:border-emerald-400 hover:text-emerald-400"
          >
            GitHub ↗
          </a>
        </div>
      </div>
    </section>
  </main>
</template>
