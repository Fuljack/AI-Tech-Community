<script setup lang="ts">
/**
 * 管理端 Dashboard（Task-C012 起使用 AdminLayout 布局）。
 * - 顶部快捷入口：写文章 / 新建项目
 * - 提示当前 Task 进度
 */
import { useRouter } from 'vue-router'
import { useAdminStore } from '@/stores/admin'

const router = useRouter()
const adminStore = useAdminStore()
</script>

<template>
  <section class="mx-auto max-w-[1120px] px-6 py-10">
    <div class="grid grid-cols-1 md:grid-cols-3 gap-6">
      <div class="rounded-xl bg-white border border-slate-200 p-6 shadow-sm">
        <p class="text-xs uppercase tracking-wider text-slate-500">登录账号</p>
        <p class="mt-2 text-xl font-semibold">{{ adminStore.admin?.username }}</p>
        <p class="mt-1 text-sm text-slate-500">
          昵称：{{ adminStore.admin?.nickname || '—' }}
        </p>
      </div>
      <div class="rounded-xl bg-white border border-slate-200 p-6 shadow-sm">
        <p class="text-xs uppercase tracking-wider text-slate-500">Token 状态</p>
        <p class="mt-2 text-xl font-semibold text-emerald-600">已登录</p>
        <p class="mt-1 text-sm text-slate-500">有效期 7 天</p>
      </div>
      <div class="rounded-xl bg-white border border-slate-200 p-6 shadow-sm">
        <p class="text-xs uppercase tracking-wider text-slate-500">当前阶段</p>
        <p class="mt-2 text-xl font-semibold">P1 · 留言板</p>
        <p class="mt-1 text-sm text-slate-500">Task-C010</p>
      </div>
    </div>

    <div class="mt-8 grid grid-cols-1 md:grid-cols-2 gap-6">
      <button
        class="group text-left rounded-xl border border-slate-200 bg-white p-6 hover:border-emerald-400 hover:shadow-sm transition"
        @click="router.push('/admin/articles/new')"
      >
        <p class="text-xs uppercase tracking-wider text-slate-500">快速入口</p>
        <p class="mt-2 text-lg font-semibold text-slate-900 group-hover:text-emerald-700">
          ✎ 写新文章
        </p>
        <p class="mt-1 text-sm text-slate-500">创建一篇新的 Markdown 文章</p>
      </button>
      <button
        class="group text-left rounded-xl border border-slate-200 bg-white p-6 hover:border-emerald-400 hover:shadow-sm transition"
        @click="router.push('/admin/projects/new')"
      >
        <p class="text-xs uppercase tracking-wider text-slate-500">快速入口</p>
        <p class="mt-2 text-lg font-semibold text-slate-900 group-hover:text-emerald-700">
          ◫ 新建项目
        </p>
        <p class="mt-1 text-sm text-slate-500">展示一个新作品到「项目」页</p>
      </button>
      <button
        class="group text-left rounded-xl border border-slate-200 bg-white p-6 hover:border-emerald-400 hover:shadow-sm transition"
        @click="router.push('/admin/messages')"
      >
        <p class="text-xs uppercase tracking-wider text-slate-500">快速入口</p>
        <p class="mt-2 text-lg font-semibold text-slate-900 group-hover:text-emerald-700">
          ✉ 管理留言
        </p>
        <p class="mt-1 text-sm text-slate-500">查看访客留言，显示 / 隐藏</p>
      </button>
    </div>
  </section>
</template>
