<script setup lang="ts">
/**
 * 三段式技能云
 * - 前端 / 后端 / AI 三组标签
 * - 不同色调克制区分（不使用高饱和彩色背景）
 */
import type { SkillStacks } from '@/types'

defineProps<{
  stacks: SkillStacks
}>()

interface Group {
  key: keyof SkillStacks
  label: string
  items: string[]
  accent: string
}

const groups = (s: SkillStacks): Group[] => [
  {
    key: 'frontend',
    label: '前端 Frontend',
    items: s.frontend,
    accent: 'text-sky-700 bg-sky-50 border-sky-200 dark:text-sky-300 dark:bg-sky-500/15 dark:border-sky-500/30',
  },
  {
    key: 'backend',
    label: '后端 Backend',
    items: s.backend,
    accent: 'text-amber-700 bg-amber-50 border-amber-200 dark:text-amber-300 dark:bg-amber-500/15 dark:border-amber-500/30',
  },
  {
    key: 'ai',
    label: 'AI / LLM',
    items: s.ai,
    accent: 'text-emerald-700 bg-emerald-50 border-emerald-200 dark:text-emerald-300 dark:bg-emerald-500/15 dark:border-emerald-500/30',
  },
]
</script>

<template>
  <div class="grid grid-cols-1 gap-8 md:grid-cols-3">
    <div
      v-for="g in groups(stacks)"
      :key="g.key"
      class="rounded-lg border border-slate-200 bg-white p-6 dark:border-slate-800 dark:bg-slate-800"
    >
      <h3 class="mb-4 text-sm font-semibold uppercase tracking-[0.12em] text-slate-500 dark:text-slate-400">
        {{ g.label }}
      </h3>
      <div class="flex flex-wrap gap-2">
        <span
          v-for="item in g.items"
          :key="item"
          class="inline-flex items-center rounded border px-3 py-1 text-sm font-medium"
          :class="g.accent"
        >
          {{ item }}
        </span>
      </div>
    </div>
  </div>
</template>
