<script setup lang="ts">
import { useRouter } from 'vue-router'

const router = useRouter()
</script>

<template>
  <main class="grid min-h-screen place-items-center bg-slate-50">
    <div class="text-center">
      <p class="text-6xl font-bold text-primary-500">404</p>
      <h1 class="mt-4 text-2xl font-semibold text-slate-900">页面不存在</h1>
      <button
        class="mt-6 rounded-md bg-primary-500 px-4 py-2 text-white hover:bg-primary-600"
        @click="router.push('/')"
      >
        回到首页
      </button>
    </div>
  </main>
</template>