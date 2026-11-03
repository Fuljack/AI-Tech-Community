<script setup lang="ts">
/**
 * 首页 Hero 区
 * - 深色背景 + 大字排版
 * - 姓名 / 头衔 / 一句话简介 / 头像
 * - 锚点按钮：项目 / 文章 / 联系我
 */
import type { Profile } from '@/types'

defineProps<{
  profile: Profile
}>()
</script>

<template>
  <section
    class="relative flex min-h-[85vh] w-full items-center overflow-hidden bg-slate-900 text-slate-100 dark:bg-slate-950"
  >
    <!-- 背景纹理：低饱和几何 + 半透明遮罩 -->
    <div
      aria-hidden
      class="absolute inset-0 bg-gradient-to-br from-slate-900 via-slate-900 to-slate-800 dark:from-slate-950 dark:via-slate-950 dark:to-slate-900"
    />
    <div
      aria-hidden
      class="absolute inset-0 opacity-[0.08]"
      style="
        background-image: radial-gradient(
          circle at 1px 1px,
          rgba(255, 255, 255, 0.5) 1px,
          transparent 0
        );
        background-size: 28px 28px;
      "
    />

    <div class="relative z-10 mx-auto w-full max-w-[1120px] px-6 py-24 sm:px-12">
      <div class="flex flex-col items-start gap-10 sm:flex-row sm:items-center">
        <!-- 头像 -->
        <div class="shrink-0">
          <div
            class="h-28 w-28 overflow-hidden rounded-full border-2 border-emerald-400/40 bg-slate-800 dark:bg-slate-800 sm:h-36 sm:w-36"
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

        <!-- 文案 -->
        <div class="flex-1">
          <p class="mb-3 text-sm font-medium uppercase tracking-[0.18em] text-emerald-400">
            Hi, I'm
          </p>
          <h1
            class="text-4xl font-bold leading-[1.1] tracking-tight text-white sm:text-6xl"
          >
            {{ profile.name }}
          </h1>
          <p
            class="mt-4 text-lg font-medium text-slate-300 sm:text-2xl dark:text-slate-200"
          >
            {{ profile.title }}
          </p>
          <p
            v-if="profile.intro"
            class="mt-6 max-w-2xl text-base leading-relaxed text-slate-400 sm:text-lg dark:text-slate-400"
          >
            {{ profile.intro }}
          </p>

          <!-- 锚点 / 链接 -->
          <div class="mt-10 flex flex-wrap items-center gap-3">
            <a
              href="#projects"
              class="inline-flex items-center rounded-md bg-emerald-500 px-5 py-3 text-sm font-semibold text-white transition hover:bg-emerald-600"
            >
              查看项目
            </a>
            <a
              href="#articles"
              class="inline-flex items-center rounded-md border border-slate-600 px-5 py-3 text-sm font-semibold text-slate-200 transition hover:border-emerald-400 hover:text-emerald-400"
            >
              阅读博客
            </a>
            <RouterLink
              to="/resume"
              class="inline-flex items-center rounded-md border border-slate-600 px-5 py-3 text-sm font-semibold text-slate-200 transition hover:border-emerald-400 hover:text-emerald-400"
            >
              查看简历
            </RouterLink>
            <RouterLink
              to="/search"
              class="inline-flex items-center gap-1.5 rounded-md border border-slate-600 px-5 py-3 text-sm font-semibold text-slate-200 transition hover:border-emerald-400 hover:text-emerald-400"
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
              搜索
            </RouterLink>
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
      </div>
    </div>
  </section>
</template>
