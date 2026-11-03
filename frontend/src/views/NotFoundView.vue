<script setup lang="ts">
import { RouterLink } from 'vue-router'
</script>

<template>
  <main class="grid min-h-[70vh] place-items-center bg-slate-50 px-6 dark:bg-slate-950">
    <div class="text-center">
      <p class="text-6xl font-bold text-emerald-500">404</p>
      <h1 class="mt-4 text-2xl font-semibold text-slate-900 dark:text-slate-100">页面不存在</h1>
      <p class="mt-2 text-sm text-slate-500 dark:text-slate-400">链接可能已失效，或页面已被移动。</p>
      <RouterLink
        to="/"
        class="mt-6 inline-flex items-center rounded-md bg-emerald-600 px-4 py-2 text-sm font-semibold text-white transition hover:bg-emerald-700"
      >
        回到首页
      </RouterLink>
    </div>
  </main>
</template>
