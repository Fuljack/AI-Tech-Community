<script setup lang="ts">
/**
 * 管理端登录（Task-B008 / F05）
 * - 表单：用户名 / 密码
 * - 失败：用 Element 风格的内联错误提示
 * - 成功：写 store + 跳 redirect 或 /admin/dashboard
 */
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAdminStore } from '@/admin/stores/admin'
import { login } from '@/shared/api/auth'

const route = useRoute()
const router = useRouter()
const adminStore = useAdminStore()

const form = reactive({
  username: '',
  password: '',
})

const submitting = ref(false)
const errorMsg = ref('')

function redirectTarget(): string {
  const r = route.query.redirect
  if (typeof r === 'string' && r.startsWith('/admin/')) return r
  return '/admin/dashboard'
}

async function onSubmit() {
  errorMsg.value = ''
  if (!form.username.trim() || !form.password) {
    errorMsg.value = '请输入用户名和密码'
    return
  }
  submitting.value = true
  try {
    const res = await login({
      username: form.username.trim(),
      password: form.password,
    })
    adminStore.setSession({
      token: res.data.token,
      admin: res.data.admin,
      expiresIn: res.data.expiresIn,
    })
    await router.replace(redirectTarget())
  } catch (e) {
    const err = e as { message?: string }
    errorMsg.value = err.message || '登录失败，请稍后再试'
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <main class="min-h-screen bg-slate-100 flex items-center justify-center px-6 py-12 dark:bg-slate-950">
    <div class="w-full max-w-md">
      <!-- Logo -->
      <div class="mb-8 flex flex-col items-center text-center">
        <div class="flex h-12 w-12 items-center justify-center rounded-xl bg-gradient-to-br from-emerald-400 to-cyan-500 text-slate-950 font-black text-xl shadow-lg">
          A
        </div>
        <h1 class="mt-4 text-2xl font-semibold text-slate-900 dark:text-white">管理端登录</h1>
        <p class="mt-1 text-sm text-slate-500 dark:text-slate-400">仅限作者本人维护内容时使用</p>
      </div>

      <!-- 表单 -->
      <form
        class="rounded-2xl bg-white backdrop-blur border border-slate-200 p-8 shadow-2xl space-y-5 dark:bg-slate-900/70 dark:border-slate-800"
        @submit.prevent="onSubmit"
      >
        <div>
          <label class="block text-sm text-slate-600 dark:text-slate-300 mb-1.5">用户名</label>
          <input
            v-model="form.username"
            type="text"
            autocomplete="username"
            placeholder="admin"
            class="w-full rounded-lg border border-slate-300 bg-white px-3 py-2.5 text-slate-900 placeholder-slate-400 outline-none focus:border-emerald-500 focus:ring-1 focus:ring-emerald-500 transition dark:border-slate-700 dark:bg-slate-950/60 dark:text-slate-100 dark:placeholder-slate-600"
          />
        </div>
        <div>
          <label class="block text-sm text-slate-600 dark:text-slate-300 mb-1.5">密码</label>
          <input
            v-model="form.password"
            type="password"
            autocomplete="current-password"
            placeholder="••••••••"
            class="w-full rounded-lg border border-slate-300 bg-white px-3 py-2.5 text-slate-900 placeholder-slate-400 outline-none focus:border-emerald-500 focus:ring-1 focus:ring-emerald-500 transition dark:border-slate-700 dark:bg-slate-950/60 dark:text-slate-100 dark:placeholder-slate-600"
          />
        </div>

        <p v-if="errorMsg" class="text-sm text-rose-600 dark:text-rose-400 -my-1">{{ errorMsg }}</p>

        <button
          type="submit"
          :disabled="submitting"
          class="w-full rounded-lg bg-emerald-500 hover:bg-emerald-400 disabled:bg-emerald-700 disabled:cursor-not-allowed text-slate-950 font-semibold py-2.5 transition shadow-lg shadow-emerald-500/20"
        >
          {{ submitting ? '登录中...' : '登录' }}
        </button>

        <p class="text-xs text-slate-500 text-center pt-1 dark:text-slate-500">
          默认账号 <code class="text-slate-600 dark:text-slate-400">admin</code> / <code class="text-slate-600 dark:text-slate-400">admin123</code>
        </p>
      </form>

      <p class="mt-6 text-center text-xs text-slate-500 dark:text-slate-500">
        <RouterLink to="/" class="hover:text-emerald-600 dark:hover:text-emerald-400 transition">← 返回前台</RouterLink>
      </p>
    </div>
  </main>
</template>
