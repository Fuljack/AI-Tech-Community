<script setup lang="ts">
/**
 * 文章目录 TOC（Task-B007 / F04）
 *  - 接收 headings: {id, text, level}[]
 *  - 点击平滑滚动到对应锚点
 *  - 滚动联动高亮当前章节（IntersectionObserver 监听 id 元素）
 */
import { onBeforeUnmount, onMounted, ref, watch } from 'vue'

export interface TocItem {
  id: string
  text: string
  level: 2 | 3
}

const props = withDefaults(
  defineProps<{
    headings?: TocItem[]
  }>(),
  { headings: () => [] },
)

const activeId = ref<string>('')
let observer: IntersectionObserver | null = null

function slugify(text: string): string {
  return text
    .toLowerCase()
    .trim()
    .replace(/\s+/g, '-')
    .replace(/[^\w\u4e00-\u9fa5-]/g, '')
}

function setupObserver() {
  observer?.disconnect()
  if (!props.headings.length) return

  observer = new IntersectionObserver(
    (entries) => {
      // 选最近进入视口的标题
      const visible = entries
        .filter((e) => e.isIntersecting)
        .sort((a, b) => a.boundingClientRect.top - b.boundingClientRect.top)
      if (visible.length) {
        activeId.value = visible[0].target.id
      }
    },
    { rootMargin: '-80px 0px -70% 0px', threshold: 0 },
  )

  props.headings.forEach((h) => {
    const el = document.getElementById(h.id)
    if (el) observer!.observe(el)
  })
}

onMounted(setupObserver)
watch(
  () => props.headings.length,
  () => setupObserver(),
)
onBeforeUnmount(() => observer?.disconnect())

function scrollTo(id: string) {
  const el = document.getElementById(id)
  if (!el) return
  const top = el.getBoundingClientRect().top + window.scrollY - 80
  window.scrollTo({ top, behavior: 'smooth' })
  // 不立刻覆写 activeId，让 IntersectionObserver 在滚动结束后自然更新
}

// 暴露 slugify 备用（让 MarkdownViewer 与此处规则保持一致）
defineExpose({ slugify })
</script>

<template>
  <aside v-if="headings.length" class="text-sm">
    <h3 class="mb-3 text-xs font-semibold uppercase tracking-[0.18em] text-slate-500 dark:text-slate-400">
      目录
    </h3>
    <ul class="space-y-1.5 border-l border-slate-200 dark:border-slate-800">
      <li
        v-for="h in headings"
        :key="h.id"
        :class="h.level === 3 ? 'pl-6' : 'pl-3'"
      >
        <a
          href="javascript:void(0)"
          class="block border-l-2 py-1 text-xs leading-snug transition"
          :class="
            activeId === h.id
              ? 'border-emerald-500 font-semibold text-emerald-700 dark:text-emerald-300'
              : 'border-transparent text-slate-500 hover:border-emerald-400 hover:text-emerald-600 dark:text-slate-400 dark:hover:text-emerald-400'
          "
          @click="scrollTo(h.id)"
        >
          {{ h.text }}
        </a>
      </li>
    </ul>
  </aside>
</template>
