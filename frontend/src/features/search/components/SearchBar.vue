<script setup lang="ts">
/**
 * 全局搜索框（Task-C013 / F10 / M7）
 *  - 输入防抖 300ms：停止输入 300ms 后才真正触发搜索
 *  - 受控组件：v-model 绑定当前关键字，@search 在防抖结束后触发
 */
import { ref, watch } from 'vue'
import { useDebounceFn } from '@vueuse/core'

const props = withDefaults(
  defineProps<{
    /** 当前关键字（受控） */
    modelValue?: string
    /** 防抖时长（ms） */
    delay?: number
    placeholder?: string
    /** 输入框尺寸 */
    size?: 'md' | 'lg'
  }>(),
  {
    modelValue: '',
    delay: 300,
    placeholder: '搜索项目 / 文章…',
    size: 'md',
  },
)

const emit = defineEmits<{
  (e: 'update:modelValue', value: string): void
  (e: 'search', value: string): void
}>()

const inner = ref(props.modelValue)

// 外部值变化时同步内部值（例如路由 query 回填 / 清空搜索）
watch(
  () => props.modelValue,
  (v) => {
    if (v !== inner.value) inner.value = v
  },
)

const trigger = useDebounceFn((value: string) => {
  emit('search', value)
}, props.delay)

const onInput = (e: Event) => {
  const v = (e.target as HTMLInputElement).value
  inner.value = v
  emit('update:modelValue', v)
  trigger(v.trim())
}

const onClear = () => {
  inner.value = ''
  emit('update:modelValue', '')
  emit('search', '')
}
</script>

<template>
  <div class="relative">
    <svg
      aria-hidden
      class="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-slate-400 dark:text-slate-500"
      fill="none"
      stroke="currentColor"
      stroke-width="2"
      viewBox="0 0 24 24"
    >
      <circle cx="11" cy="11" r="7" />
      <path d="m20 20-3.5-3.5" stroke-linecap="round" />
    </svg>

    <input
      type="search"
      :value="inner"
      :placeholder="placeholder"
      class="w-full rounded-md border border-slate-200 bg-white text-slate-700 placeholder:text-slate-400 focus:border-emerald-400 focus:outline-none focus:ring-2 focus:ring-emerald-200 dark:border-slate-700 dark:bg-slate-800 dark:text-slate-100 dark:placeholder:text-slate-500 dark:focus:border-emerald-500 dark:focus:ring-emerald-500/30"
      :class="size === 'lg' ? 'py-3 pl-9 pr-9 text-base' : 'py-2 pl-9 pr-9 text-sm'"
      @input="onInput"
    />

    <button
      v-if="inner"
      type="button"
      aria-label="清空搜索"
      class="absolute right-3 top-1/2 -translate-y-1/2 text-slate-400 transition hover:text-slate-600 dark:text-slate-500 dark:hover:text-slate-300"
      @click="onClear"
    >
      <svg
        aria-hidden
        class="h-4 w-4"
        fill="none"
        stroke="currentColor"
        stroke-width="2"
        viewBox="0 0 24 24"
      >
        <path d="M6 6l12 12M18 6L6 18" stroke-linecap="round" />
      </svg>
    </button>
  </div>
</template>
