<script setup lang="ts">
/**
 * 单图字段 ImageField（管理端表单用）
 *
 * 组合三件套：
 *  1) 预览：当前值渲染（失败/空都有占位，不破图）
 *  2) 「从媒体库选择」：打开 MediaLibraryDialog，选中后回填
 *  3) 手填 URL 输入框：保留外链兼容（https://... 或 /uploads/...）
 *
 * 用法：<ImageField v-model="form.cover" label="封面" />
 */
import { computed, ref } from 'vue'
import AppImage from '@/components/common/AppImage.vue'
import MediaLibraryDialog from '@/components/admin/MediaLibraryDialog.vue'

const props = withDefaults(
  defineProps<{
    modelValue?: string
    label?: string
    placeholder?: string
    /** 预览区宽高比类，默认 16/9 */
    aspectClass?: string
    hint?: string
  }>(),
  {
    modelValue: '',
    label: '图片',
    placeholder: 'https://... 或 /uploads/2026/11/xxx.png',
    aspectClass: 'aspect-[16/9]',
    hint: '',
  },
)

const emit = defineEmits<{
  (e: 'update:modelValue', v: string): void
}>()

const dialogVisible = ref(false)

const inputClass =
  'mt-1 w-full rounded-md border border-slate-300 bg-white dark:border-slate-600 dark:bg-slate-800 px-3 py-2 text-sm focus:border-emerald-500 focus:outline-none focus:ring-1 focus:ring-emerald-500 text-slate-900 placeholder:text-slate-400 dark:text-slate-100 dark:placeholder:text-slate-500'

const value = computed(() => props.modelValue ?? '')

function onPick(paths: string[]) {
  if (paths[0]) emit('update:modelValue', paths[0])
}

function clear() {
  emit('update:modelValue', '')
}
</script>

<template>
  <div class="block">
    <div class="flex items-center justify-between">
      <span class="text-xs text-slate-500 dark:text-slate-400">{{ label }}</span>
      <div class="flex items-center gap-2">
        <button
          type="button"
          class="rounded-md bg-emerald-500 px-2.5 py-1 text-xs font-semibold text-white hover:bg-emerald-600"
          @click="dialogVisible = true"
        >
          从媒体库选择
        </button>
        <button
          v-if="value"
          type="button"
          class="rounded-md border border-slate-300 px-2.5 py-1 text-xs text-slate-600 hover:bg-slate-50 dark:border-slate-600 dark:text-slate-300 dark:hover:bg-slate-800"
          @click="clear"
        >
          清除
        </button>
      </div>
    </div>

    <!-- 预览 -->
    <div
      class="mt-2 w-full overflow-hidden rounded-lg border border-slate-200 dark:border-slate-700"
      :class="aspectClass"
    >
      <AppImage :src="value" :alt="label" placeholder="尚未设置图片" />
    </div>

    <!-- 手填 URL（兼容外链） -->
    <input
      :value="value"
      type="text"
      :class="inputClass"
      :placeholder="placeholder"
      @input="emit('update:modelValue', ($event.target as HTMLInputElement).value)"
    />
    <p v-if="hint" class="mt-1 text-[11px] text-slate-400 dark:text-slate-500">{{ hint }}</p>

    <MediaLibraryDialog
      v-model="dialogVisible"
      title="媒体库 · 选择图片"
      @select="onPick"
    />
  </div>
</template>
