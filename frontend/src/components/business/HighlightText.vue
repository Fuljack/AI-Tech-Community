<script setup lang="ts">
/**
 * 关键字高亮（Task-C013 / F10 / M7）
 *  - 把文本中命中关键字的片段包进 <mark>
 *  - 用 v-html 渲染，所以必须先转义原始文本，只允许 <mark> 这一个标签进 DOM
 */
import { computed } from 'vue'

const props = withDefaults(
  defineProps<{
    /** 原始文本 */
    text?: string
    /** 关键字 */
    keyword?: string
  }>(),
  {
    text: '',
    keyword: '',
  },
)

/** 转义 HTML，避免原始文本里的尖括号变成标签 */
const escapeHtml = (s: string) =>
  s.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;').replace(/"/g, '&quot;')

const highlighted = computed(() => {
  const source = props.text ?? ''
  const kw = (props.keyword ?? '').trim()
  if (!source) return ''
  const escapedText = escapeHtml(source)
  if (!kw) return escapedText

  // 正则特殊字符先转义，避免用户输入的 . * 等被当作通配符
  const escapedKeyword = kw.replace(/[.*+?^${}()|[\]\\]/g, '\\$&')
  return escapedText.replace(
    new RegExp(`(${escapedKeyword})`, 'gi'),
    '<mark class="rounded bg-amber-100 px-0.5 text-slate-900 dark:bg-amber-400/25 dark:text-amber-100">$1</mark>',
  )
})
</script>

<template>
  <!-- eslint-disable-next-line vue/no-v-html -->
  <span v-if="highlighted" v-html="highlighted" />
</template>
