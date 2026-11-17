<script setup lang="ts">
/**
 * Section 标题：编号小字 + 大标题
 * 贯穿全站统一节奏
 */
defineProps<{
  index: string
  title: string
  caption?: string
}>()
</script>

<template>
  <div class="mb-12">
    <p class="mb-2 text-sm font-semibold uppercase tracking-[0.18em] text-emerald-600 dark:text-emerald-400">
      {{ index }}
    </p>
    <h2 class="text-3xl font-bold tracking-tight text-slate-900 dark:text-slate-100 sm:text-4xl">
      {{ title }}
    </h2>
    <p v-if="caption" class="mt-3 max-w-2xl text-base text-slate-500 dark:text-slate-400">
      {{ caption }}
    </p>
  </div>
</template>
