<script setup lang="ts">
/**
 * 管理端 · 个人资料（本轮只做头像，路由 /admin/profile）
 *
 * 目标：头像由管理页控制——从媒体库选图或当场上传，也可手填外链。
 * 保存走 PUT /api/admin/profile/avatar（本轮新增的最小字段级接口），
 * 保存后前台 Hero 的头像立即生效（前台读 GET /api/profile）。
 */
import { onMounted, ref } from 'vue'
import AppImage from '@/shared/components/AppImage.vue'
import ImageField from '@/admin/components/ImageField.vue'
import { fetchProfile, updateProfileAvatar } from '@/shared/api/profile'

const avatar = ref('')
const name = ref('')
const title = ref('')
const loading = ref(false)
const saving = ref(false)
const errorMsg = ref('')
const successMsg = ref('')

async function load() {
  loading.value = true
  errorMsg.value = ''
  try {
    const res = await fetchProfile()
    avatar.value = res.data?.avatar ?? ''
    name.value = res.data?.name ?? ''
    title.value = res.data?.title ?? ''
  } catch (e) {
    errorMsg.value = (e as { message?: string })?.message ?? '加载失败'
  } finally {
    loading.value = false
  }
}

async function onSave() {
  saving.value = true
  errorMsg.value = ''
  successMsg.value = ''
  try {
    const res = await updateProfileAvatar(avatar.value.trim())
    avatar.value = res.data?.avatar ?? ''
    successMsg.value = '头像已保存，前台刷新即可看到'
    setTimeout(() => (successMsg.value = ''), 3000)
  } catch (e) {
    errorMsg.value = (e as { message?: string })?.message ?? '保存失败'
  } finally {
    saving.value = false
  }
}

onMounted(load)
</script>

<template>
  <section class="mx-auto max-w-[900px] px-6 py-6">
    <div class="mb-4">
      <h1 class="text-xl font-semibold text-slate-900 dark:text-slate-100">个人资料</h1>
      <p class="text-sm text-slate-500 dark:text-slate-400">
        头像可从媒体库选择或当场上传，也可手填外链；保存后前台首页与简历页立即生效。
      </p>
    </div>

    <div
      v-if="errorMsg"
      class="mb-4 rounded-md border border-rose-200 bg-rose-50 px-4 py-2 text-sm text-rose-700 dark:border-rose-500/40 dark:bg-rose-500/10 dark:text-rose-300"
    >
      {{ errorMsg }}
    </div>
    <div
      v-if="successMsg"
      class="mb-4 rounded-md border border-emerald-200 bg-emerald-50 px-4 py-2 text-sm text-emerald-700 dark:border-emerald-500/30 dark:bg-emerald-500/15 dark:text-emerald-300"
    >
      {{ successMsg }}
    </div>

    <div v-if="loading" class="py-12 text-center text-slate-400 dark:text-slate-500">加载中…</div>

    <div v-else class="grid gap-6 md:grid-cols-[220px_1fr]">
      <!-- 圆形头像预览 -->
      <div class="flex flex-col items-center gap-3">
        <div
          class="h-40 w-40 overflow-hidden rounded-full border border-slate-200 dark:border-slate-700"
        >
          <AppImage :src="avatar" alt="头像预览" placeholder="未设置头像" error-text="头像加载失败" />
        </div>
        <p class="text-xs text-slate-400 dark:text-slate-500">圆形裁切效果预览</p>
      </div>

      <!-- 表单 -->
      <div class="rounded-xl border border-slate-200 bg-white p-5 dark:border-slate-700 dark:bg-slate-800">
        <p v-if="name || title" class="mb-3 text-sm text-slate-600 dark:text-slate-300">
          {{ name }}<span v-if="title" class="ml-2 text-xs text-slate-400">{{ title }}</span>
        </p>

        <ImageField
          v-model="avatar"
          label="头像"
          aspect-class="aspect-square max-w-[240px]"
          hint="建议正方形图片，前台按圆形展示；留空则前台显示统一占位。"
        />

        <div class="mt-4 flex justify-end">
          <button
            type="button"
            class="rounded-md bg-emerald-500 px-4 py-1.5 text-sm font-semibold text-white transition hover:bg-emerald-600 disabled:opacity-50"
            :disabled="saving"
            @click="onSave"
          >
            {{ saving ? '保存中…' : '保存头像' }}
          </button>
        </div>
      </div>
    </div>
  </section>
</template>
