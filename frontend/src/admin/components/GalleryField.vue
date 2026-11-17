<script setup lang="ts">
/**
 * 多图字段 GalleryField（项目 Gallery 用）
 *
 *  - 缩略图按顺序展示，支持「上移 / 下移 / 删除」，顺序即保存顺序
 *  - 「从媒体库选择」可一次选多张，追加到末尾（自动去重）
 *  - 保留手填 URL 追加输入框，兼容外链
 */
import { computed, ref } from 'vue'
import AppImage from '@/shared/components/AppImage.vue'
import MediaLibraryDialog from '@/admin/components/MediaLibraryDialog.vue'

const props = withDefaults(
  defineProps<{
    modelValue?: string[]
    label?: string
    hint?: string
  }>(),
  { modelValue: () => [], label: '截图（Gallery）', hint: '' },
)

const emit = defineEmits<{
  (e: 'update:modelValue', v: string[]): void
}>()

const dialogVisible = ref(false)
const manualUrl = ref('')

const list = computed(() => props.modelValue ?? [])

function commit(next: string[]) {
  emit('update:modelValue', next)
}

function onPick(paths: string[]) {
  const merged = [...list.value]
  paths.forEach((p) => {
    if (p && !merged.includes(p)) merged.push(p)
  })
  commit(merged)
}

function removeAt(index: number) {
  commit(list.value.filter((_, i) => i !== index))
}

function move(index: number, delta: number) {
  const next = [...list.value]
  const target = index + delta
  if (target < 0 || target >= next.length) return
  ;[next[index], next[target]] = [next[target], next[index]]
  commit(next)
}

function addManual() {
  const url = manualUrl.value.trim()
  if (!url) return
  if (list.value.includes(url)) {
    manualUrl.value = ''
    return
  }
  commit([...list.value, url])
  manualUrl.value = ''
}
</script>

<template>
  <div class="rounded-xl border border-slate-200 bg-white p-5 dark:border-slate-700 dark:bg-slate-800">
    <div class="mb-3 flex flex-wrap items-center justify-between gap-2">
      <h3 class="text-sm font-semibold text-slate-700 dark:text-slate-300">
        {{ label }}
        <span class="ml-1 text-xs font-normal text-slate-400 dark:text-slate-500">
          共 {{ list.length }} 张
        </span>
      </h3>
      <button
        type="button"
        class="rounded-md bg-emerald-500 px-2.5 py-1 text-xs font-semibold text-white hover:bg-emerald-600"
        @click="dialogVisible = true"
      >
        从媒体库选择（可多选）
      </button>
    </div>

    <!-- 空状态 -->
    <p
      v-if="!list.length"
      class="rounded-lg border border-dashed border-slate-300 px-4 py-6 text-center text-xs text-slate-400 dark:border-slate-600 dark:text-slate-500"
    >
      还没有截图。点「从媒体库选择」可一次勾选多张，按选择顺序展示；也可在下方手填 URL 追加。
    </p>

    <!-- 缩略图列表 -->
    <div v-else class="grid grid-cols-2 gap-3 sm:grid-cols-3">
      <div
        v-for="(src, idx) in list"
        :key="`${src}-${idx}`"
        class="overflow-hidden rounded-lg border border-slate-200 dark:border-slate-700"
      >
        <div class="aspect-[4/3] w-full bg-slate-100 dark:bg-slate-700">
          <AppImage :src="src" :alt="`截图 ${idx + 1}`" placeholder="图片缺失" error-text="加载失败" />
        </div>
        <div class="flex items-center justify-between gap-1 px-2 py-1.5">
          <span class="text-[11px] text-slate-500 dark:text-slate-400">#{{ idx + 1 }}</span>
          <div class="flex items-center gap-1">
            <button
              type="button"
              class="rounded border border-slate-300 px-1.5 py-0.5 text-[11px] text-slate-600 disabled:opacity-40 dark:border-slate-600 dark:text-slate-300"
              :disabled="idx === 0"
              title="上移"
              @click="move(idx, -1)"
            >
              ↑
            </button>
            <button
              type="button"
              class="rounded border border-slate-300 px-1.5 py-0.5 text-[11px] text-slate-600 disabled:opacity-40 dark:border-slate-600 dark:text-slate-300"
              :disabled="idx === list.length - 1"
              title="下移"
              @click="move(idx, 1)"
            >
              ↓
            </button>
            <button
              type="button"
              class="rounded border border-rose-300 px-1.5 py-0.5 text-[11px] text-rose-600 hover:bg-rose-50 dark:border-rose-500/40 dark:text-rose-400 dark:hover:bg-rose-500/10"
              title="移除"
              @click="removeAt(idx)"
            >
              移除
            </button>
          </div>
        </div>
      </div>
    </div>

    <!-- 手填 URL 追加 -->
    <div class="mt-3 flex gap-2">
      <input
        v-model="manualUrl"
        type="text"
        placeholder="手填图片 URL（https://... 或 /uploads/...），回车追加"
        class="w-full rounded-md border border-slate-300 bg-white px-3 py-2 text-xs text-slate-900 placeholder:text-slate-400 focus:border-emerald-500 focus:outline-none focus:ring-1 focus:ring-emerald-500 dark:border-slate-600 dark:bg-slate-800 dark:text-slate-100"
        @keyup.enter="addManual"
      />
      <button
        type="button"
        class="shrink-0 rounded-md border border-slate-300 px-3 py-1.5 text-xs text-slate-600 hover:bg-slate-50 dark:border-slate-600 dark:text-slate-300 dark:hover:bg-slate-700"
        @click="addManual"
      >
        追加
      </button>
    </div>
    <p v-if="hint" class="mt-1 text-[11px] text-slate-400 dark:text-slate-500">{{ hint }}</p>

    <MediaLibraryDialog
      v-model="dialogVisible"
      multiple
      title="媒体库 · 选择截图（可多选）"
      @select="onPick"
    />
  </div>
</template>
