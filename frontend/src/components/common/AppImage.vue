<script setup lang="ts">
/**
 * 统一图片组件 AppImage（前台 / 管理端共用）
 *
 * 解决的问题：项目里各处直接写 <img :src="x">，一旦 src 为空或文件不存在（404）
 * 浏览器就渲染成破图 / alt 文本，且没有任何提示。本组件统一提供：
 *  1) src 归一化：空值 / 相对路径（uploads/... → /uploads/...）/ 绝对 URL / data / blob
 *  2) 加载失败兜底：@error 后切换为占位块，并显示「图片加载失败」，绝不静默破图
 *  3) 空值占位：无图时显示占位图标 + 文案，可选提示「可在管理后台上传」
 *
 * 用法：父级负责尺寸（aspect-[4/3] / h-28 w-28 等），本组件撑满父级。
 */
import { computed, ref, watch } from 'vue'

const props = withDefaults(
  defineProps<{
    /** 图片地址：/uploads/... | https://... | 空 */
    src?: string | null
    alt?: string
    /** 无图时的占位文案 */
    placeholder?: string
    /** 无图时是否提示「可在管理后台上传」（前台空状态用） */
    uploadHint?: boolean
    /** 填充方式 */
    fit?: 'cover' | 'contain'
    /** 失败占位是否显示换图提示 */
    errorText?: string
    /** 是否懒加载 */
    lazy?: boolean
  }>(),
  {
    src: '',
    alt: '',
    placeholder: '暂无图片',
    uploadHint: false,
    fit: 'cover',
    errorText: '图片加载失败',
    lazy: true,
  },
)

const failed = ref(false)

/** 归一化：空 → ''；外链/内联 → 原样；相对路径 → 补前导 / */
const normalized = computed(() => {
  const raw = (props.src ?? '').trim()
  if (!raw) return ''
  if (/^(https?:)?\/\//i.test(raw) || raw.startsWith('data:') || raw.startsWith('blob:')) return raw
  return raw.startsWith('/') ? raw : `/${raw}`
})

watch(normalized, () => {
  failed.value = false
})

const imgClass = computed(() => [
  'h-full w-full',
  props.fit === 'contain' ? 'object-contain' : 'object-cover',
])
</script>

<template>
  <div class="relative h-full w-full overflow-hidden">
    <img
      v-if="normalized && !failed"
      :src="normalized"
      :alt="alt"
      :class="imgClass"
      :loading="lazy ? 'lazy' : 'eager'"
      @error="failed = true"
    />

    <!-- 空值 / 加载失败统一占位 -->
    <div
      v-else
      class="flex h-full w-full flex-col items-center justify-center gap-1 bg-slate-100 px-2 text-center text-slate-400 dark:bg-slate-800 dark:text-slate-500"
      :title="failed ? errorText : placeholder"
    >
      <svg
        aria-hidden
        class="h-6 w-6 shrink-0 opacity-60"
        fill="none"
        stroke="currentColor"
        stroke-width="1.6"
        viewBox="0 0 24 24"
      >
        <rect x="3" y="4" width="18" height="16" rx="2" />
        <circle cx="8.5" cy="9.5" r="1.5" />
        <path d="m4 17 4.5-4.5 3 3L15 12l5 5" stroke-linecap="round" stroke-linejoin="round" />
      </svg>
      <span class="text-[11px] leading-tight">
        {{ failed ? errorText : placeholder }}
      </span>
      <span v-if="uploadHint" class="text-[10px] leading-tight opacity-80">可在管理后台上传</span>
    </div>
  </div>
</template>
