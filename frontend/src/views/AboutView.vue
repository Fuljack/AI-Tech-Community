<script setup lang="ts">
/**
 * 个人介绍页 AboutView（Task-B005 / F02）
 *  Section 节奏：Hero(浅灰) → 关注方向(白) → 三段技能栈(浅灰) → 关于我 Markdown(白)
 *  参考 UI_DESIGN.md § 页面结构。
 */
import { computed, defineAsyncComponent, onMounted, ref } from 'vue'
import SectionHeader from '@/components/business/SectionHeader.vue'
import SkillCloud from '@/components/business/SkillCloud.vue'
import { fetchProfile } from '@/api/profile'
import type { Profile, SkillStacks } from '@/types'

/**
 * 体积优化（Task-D017-4）：MarkdownViewer（markdown-it，约 283 KB）改为异步组件，
 * 页面骨架与接口数据先出，正文 Markdown 渲染器等 chunk 到达再渲染；mounted 并行预取。
 */
const loadMarkdownViewer = () => import('@/components/business/MarkdownViewer.vue')
const MarkdownViewer = defineAsyncComponent({ loader: loadMarkdownViewer, delay: 0 })

const profile = ref<Profile | null>(null)
const loading = ref(true)

onMounted(async () => {
  void loadMarkdownViewer()
  try {
    const res = await fetchProfile()
    profile.value = res.data
  } finally {
    loading.value = false
  }
})

const stacks = computed<SkillStacks>(() => ({
  frontend: profile.value?.frontendStack ?? [],
  backend: profile.value?.backendStack ?? [],
  ai: profile.value?.aiStack ?? [],
}))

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
    <!-- Hero · 浅灰（与首页深色 Hero 形成对比） -->
    <section class="bg-slate-50 dark:bg-slate-950">
      <div class="mx-auto max-w-[1120px] px-6 py-24 sm:px-12 sm:py-32">
        <div v-if="loading" class="text-slate-400 dark:text-slate-500">加载中...</div>
        <div v-else-if="profile" class="flex flex-col items-start gap-8 sm:flex-row sm:items-center">
          <div class="shrink-0">
            <div
              class="h-32 w-32 overflow-hidden rounded-full border-2 border-emerald-400/40 bg-slate-200 dark:bg-slate-800 sm:h-40 sm:w-40"
            >
              <img
                v-if="profile.avatar"
                :src="profile.avatar"
                :alt="profile.name"
                class="h-full w-full object-cover"
                loading="lazy"
              />
            </div>
          </div>

          <div class="flex-1">
            <p class="mb-3 text-sm font-medium uppercase tracking-[0.18em] text-emerald-600 dark:text-emerald-400">
              About
            </p>
            <h1 class="text-4xl font-bold leading-[1.1] tracking-tight text-slate-900 dark:text-slate-100 sm:text-5xl">
              {{ profile.name }}
            </h1>
            <p class="mt-3 text-lg font-medium text-slate-600 dark:text-slate-300 sm:text-xl">
              {{ profile.title }}
            </p>
            <p v-if="profile.intro" class="mt-5 max-w-2xl text-base leading-relaxed text-slate-500 dark:text-slate-400 sm:text-lg">
              {{ profile.intro }}
            </p>

            <div v-if="profile.focus?.length" class="mt-6 flex flex-wrap gap-2">
              <span
                v-for="t in profile.focus"
                :key="t"
                class="rounded border border-emerald-200 bg-emerald-50 px-3 py-1 text-sm font-medium text-emerald-700 dark:border-emerald-500/30 dark:bg-emerald-500/15 dark:text-emerald-300"
              >
                {{ t }}
              </span>
            </div>

            <p v-if="profile.location" class="mt-6 text-sm text-slate-400 dark:text-slate-500">
              📍 {{ profile.location }}
            </p>
          </div>
        </div>
        <div v-else class="text-slate-400 dark:text-slate-500">暂无个人信息。</div>
      </div>
    </section>

    <!-- Section 01 · 三段技能栈（白色） -->
    <section id="skills" class="bg-white dark:bg-slate-900">
      <div class="mx-auto max-w-[1120px] px-6 py-24 sm:px-12 sm:py-32">
        <SectionHeader
          index="01."
          title="技能栈"
          caption="前端 / 后端 / AI 三条主线，构成完整的全栈 + AI 应用开发能力。"
        />
        <SkillCloud :stacks="stacks" />
      </div>
    </section>

    <!-- Section 02 · 关于我（浅灰 · 长文阅读） -->
    <section id="about-md" class="bg-slate-50 dark:bg-slate-950">
      <div class="mx-auto max-w-[1120px] px-6 py-24 sm:px-12 sm:py-32">
        <SectionHeader
          index="02."
          title="关于我"
          caption="一段 Markdown 长文，从工作内容到工作流。"
        />
        <MarkdownViewer :source="profile?.about || fallbackAbout" />
      </div>
    </section>
  </main>
</template>
