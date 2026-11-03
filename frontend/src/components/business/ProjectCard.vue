<script setup lang="ts">
/**
 * 项目卡片（首页 highlight 用）
 * - 封面占位 / 标题 / 副标题 / 技术栈标签 / hover 微动效
 */
import type { Project } from '@/types'

defineProps<{
  project: Project
}>()

const flatStack = (p: Project): string[] => {
  if (!p.techStack) return []
  return [...p.techStack.frontend, ...p.techStack.backend, ...p.techStack.ai]
}
</script>

<template>
  <article
    class="group flex flex-col overflow-hidden rounded-lg border border-slate-200 bg-white transition hover:-translate-y-0.5 hover:shadow-[0_4px_12px_rgba(15,23,42,0.08)] dark:border-slate-800 dark:bg-slate-800 dark:hover:shadow-[0_4px_12px_rgba(0,0,0,0.35)]"
  >
    <!-- 封面占位（4:3 比例，保持视觉一致） -->
    <div class="relative aspect-[4/3] w-full overflow-hidden bg-slate-100 dark:bg-slate-700">
      <img
        v-if="project.cover"
        :src="project.cover"
        :alt="project.title"
        class="h-full w-full object-cover transition duration-300 group-hover:scale-[1.03]"
        loading="lazy"
      />
      <div
        v-else
        class="flex h-full w-full items-center justify-center text-sm text-slate-400 dark:text-slate-500"
      >
        {{ project.category || 'Project' }}
      </div>
      <span
        v-if="project.category"
        class="absolute left-3 top-3 rounded bg-white/90 px-2 py-0.5 text-xs font-semibold text-slate-700 dark:bg-slate-900/90 dark:text-slate-200"
      >
        {{ project.category }}
      </span>
    </div>

    <div class="flex flex-1 flex-col p-5">
      <h3 class="text-lg font-semibold text-slate-900 group-hover:text-emerald-600 dark:text-slate-100 dark:group-hover:text-emerald-400">
        {{ project.title }}
      </h3>
      <p v-if="project.subtitle" class="mt-1 text-sm text-slate-500 dark:text-slate-400">
        {{ project.subtitle }}
      </p>

      <div v-if="flatStack(project).length" class="mt-4 flex flex-wrap gap-1.5">
        <span
          v-for="t in flatStack(project).slice(0, 5)"
          :key="t"
          class="rounded border border-slate-200 bg-slate-50 px-2 py-0.5 text-xs text-slate-600 dark:border-slate-700 dark:bg-slate-700/60 dark:text-slate-300"
        >
          {{ t }}
        </span>
      </div>
    </div>
  </article>
</template>
