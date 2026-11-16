<script setup lang="ts">
/**
 * 首页 Hero 区（Day 10 · Hero 动画）
 * - 深色背景 + 大字排版
 * - 姓名 / 头衔 / 一句话简介 / 头像
 * - 锚点按钮：项目 / 文章 / 联系我
 * - 动画：@vueuse/motion —— v-motion 指令做 stagger 进场动画；useScroll 做滚动视差
 */
import { computed } from 'vue'
import { useWindowScroll } from '@vueuse/core'
import AppImage from '@/components/common/AppImage.vue'
import type { Profile } from '@/types'

defineProps<{
  profile: Profile
}>()

// ---- 滚动视差：三层（渐变层 / 纹理层 / 内容层）以不同速率跟随滚动，形成深度感 ----
// 尊重系统「减少动态效果」偏好：开启时禁用视差位移（入场动画仍保留，强度适中）
const reducedMotion =
  typeof window !== 'undefined' &&
  window.matchMedia('(prefers-reduced-motion: reduce)').matches
const { y } = useWindowScroll()

// 系数越大位移越快（视觉上越“近”）：内容 0.18、纹理 0.3、渐变 0.5
const parallax = (k: number) => {
  if (reducedMotion) return 'translate3d(0, 0, 0)'
  return `translate3d(0, ${y.value * k}px, 0)`
}
const gradientStyle = computed(() => ({ transform: parallax(0.5) }))
const textureStyle = computed(() => ({ transform: parallax(0.3) }))
// 内容层随滚动缓慢上浮 + 渐隐，与下方 Section 平滑衔接
const contentStyle = computed(() => ({
  transform: parallax(0.18),
  opacity: 1 - Math.min(y.value / 560, 0.75),
}))
</script>

<template>
  <section
    class="relative flex min-h-[85vh] w-full items-center overflow-hidden bg-slate-900 text-slate-100 dark:bg-slate-950"
  >
    <!-- 背景渐变层（视差层 · 位移最快，视觉最“近”） -->
    <div
      aria-hidden
      class="absolute inset-0 bg-gradient-to-br from-slate-900 via-slate-900 to-slate-800 dark:from-slate-950 dark:via-slate-950 dark:to-slate-900"
      :style="gradientStyle"
    />
    <!-- 点阵纹理层（视差层 · 中速） -->
    <div
      aria-hidden
      class="absolute inset-0 opacity-[0.08]"
      :style="textureStyle"
      style="
        background-image: radial-gradient(
          circle at 1px 1px,
          rgba(255, 255, 255, 0.5) 1px,
          transparent 0
        );
        background-size: 28px 28px;
      "
    />

    <!-- 内容层（视差层 · 最慢 + 随滚动渐隐） -->
    <div
      class="relative z-10 mx-auto w-full max-w-[1120px] px-6 py-24 sm:px-12"
      :style="contentStyle"
    >
      <div class="flex flex-col items-start gap-10 sm:flex-row sm:items-center">
        <!-- 头像：左侧滑入 + 缩放（进场动画 1） -->
        <div
          v-motion
          :initial="{ opacity: 0, x: -48, scale: 0.9 }"
          :enter="{ opacity: 1, x: 0, scale: 1, transition: { duration: 600, ease: 'easeOut' } }"
          class="shrink-0"
        >
          <div
            class="h-28 w-28 overflow-hidden rounded-full border-2 border-emerald-400/40 bg-slate-800 dark:bg-slate-800 sm:h-36 sm:w-36"
          >
            <AppImage
              :src="profile.avatar"
              :alt="profile.name"
              placeholder="未设置头像"
              error-text="头像加载失败"
              upload-hint
            />
          </div>
        </div>

        <!-- 文案：自上而下 stagger 进场 -->
        <div class="flex-1">
          <p
            v-motion
            :initial="{ opacity: 0, y: -14 }"
            :enter="{ opacity: 1, y: 0, transition: { delay: 150, duration: 500, ease: 'easeOut' } }"
            class="mb-3 text-sm font-medium uppercase tracking-[0.18em] text-emerald-400"
          >
            Hi, I'm
          </p>
          <h1
            v-motion
            :initial="{ opacity: 0, y: 28 }"
            :enter="{ opacity: 1, y: 0, transition: { delay: 250, duration: 700, ease: 'easeOut' } }"
            class="text-4xl font-bold leading-[1.1] tracking-tight text-white sm:text-6xl"
          >
            {{ profile.name }}
          </h1>
          <p
            v-motion
            :initial="{ opacity: 0, y: 20 }"
            :enter="{ opacity: 1, y: 0, transition: { delay: 400, duration: 600, ease: 'easeOut' } }"
            class="mt-4 text-lg font-medium text-slate-300 sm:text-2xl dark:text-slate-200"
          >
            {{ profile.title }}
          </p>
          <p
            v-if="profile.intro"
            v-motion
            :initial="{ opacity: 0, y: 20 }"
            :enter="{ opacity: 1, y: 0, transition: { delay: 550, duration: 600, ease: 'easeOut' } }"
            class="mt-6 max-w-2xl text-base leading-relaxed text-slate-400 sm:text-lg dark:text-slate-400"
          >
            {{ profile.intro }}
          </p>

          <!-- 锚点 / 链接：最后整组上浮 -->
          <div
            v-motion
            :initial="{ opacity: 0, y: 20 }"
            :enter="{ opacity: 1, y: 0, transition: { delay: 700, duration: 600, ease: 'easeOut' } }"
            class="mt-10 flex flex-wrap items-center gap-3"
          >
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
