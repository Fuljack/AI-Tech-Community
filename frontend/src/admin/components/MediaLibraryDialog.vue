<script setup lang="ts">
/**
 * 媒体库选图弹窗 MediaLibraryDialog
 *
 * 能力（对应后端 /api/admin/upload/*）：
 *  - 浏览 uploads 目录已有文件（含运维手工拷入的，后端默认递归 + 按修改时间倒序）
 *  - 当场上传本地图片（多选上传，逐张调 POST /api/admin/upload/image）
 *  - 选中回填：single 模式点图即选中并关闭；multiple 模式勾选后「确定」
 *  - 删除文件（DELETE /api/admin/upload/file，被引用时后端 409，原样展示中文原因）
 *
 * 空状态给出明确指引：本地上传 或 运维把文件放进服务器 uploads/ 目录后点刷新。
 */
import { computed, onBeforeUnmount, ref, watch } from 'vue'
import {
  deleteUploadFile,
  fetchUploadFiles,
  uploadImage,
  type UploadFileItem,
} from '@/admin/api/upload'

const props = withDefaults(
  defineProps<{
    modelValue: boolean
    /** 多选模式（Gallery 用） */
    multiple?: boolean
    title?: string
  }>(),
  { multiple: false, title: '媒体库 · 选择图片' },
)

const emit = defineEmits<{
  (e: 'update:modelValue', v: boolean): void
  (e: 'select', paths: string[]): void
}>()

const PAGE_SIZE = 24

const items = ref<UploadFileItem[]>([])
const total = ref(0)
const current = ref(1)
const keyword = ref('')
const loading = ref(false)
const errorMsg = ref('')
const tipMsg = ref('')
const uploading = ref(false)
const uploadProgress = ref('')
const selected = ref<string[]>([])
const fileInput = ref<HTMLInputElement | null>(null)
const brokenPaths = ref<string[]>([])

const pageCount = computed(() => Math.max(1, Math.ceil(total.value / PAGE_SIZE)))

function close() {
  emit('update:modelValue', false)
}

async function load() {
  loading.value = true
  errorMsg.value = ''
  try {
    const res = await fetchUploadFiles({
      current: current.value,
      size: PAGE_SIZE,
      keyword: keyword.value.trim() || undefined,
      recursive: true,
    })
    items.value = res.data?.records ?? []
    total.value = res.data?.total ?? items.value.length
  } catch (e) {
    errorMsg.value = (e as { message?: string })?.message ?? '读取媒体库失败'
  } finally {
    loading.value = false
  }
}

function onSearch() {
  current.value = 1
  void load()
}

function goPage(p: number) {
  if (p < 1 || p > pageCount.value || p === current.value) return
  current.value = p
  void load()
}

function isSelected(path: string) {
  return selected.value.includes(path)
}

function pick(item: UploadFileItem) {
  if (props.multiple) {
    selected.value = isSelected(item.path)
      ? selected.value.filter((p) => p !== item.path)
      : [...selected.value, item.path]
    return
  }
  // 单选：点图直接回填并关闭，少一次点击
  selected.value = [item.path]
  emit('select', [item.path])
  close()
}

function confirmSelect() {
  if (!selected.value.length) {
    errorMsg.value = '请先选择图片'
    return
  }
  emit('select', [...selected.value])
  close()
}

function triggerUpload() {
  fileInput.value?.click()
}

async function onFileChange(evt: Event) {
  const input = evt.target as HTMLInputElement
  const files = Array.from(input.files ?? [])
  input.value = ''
  if (!files.length) return

  errorMsg.value = ''
  tipMsg.value = ''
  uploading.value = true
  const uploaded: string[] = []
  const failed: string[] = []
  try {
    for (let i = 0; i < files.length; i += 1) {
      uploadProgress.value = `正在上传 ${i + 1}/${files.length}：${files[i].name}`
      try {
        const res = await uploadImage(files[i])
        if (res.data?.url) uploaded.push(res.data.url)
      } catch (e) {
        failed.push(`${files[i].name}：${(e as { message?: string })?.message ?? '上传失败'}`)
      }
    }
  } finally {
    uploading.value = false
    uploadProgress.value = ''
  }

  if (uploaded.length) {
    tipMsg.value = `已上传 ${uploaded.length} 张${
      failed.length ? `，${failed.length} 张失败` : ''
    }`
    if (failed.length) errorMsg.value = failed.join('；')
    // 新图排在最前（后端按修改时间倒序），回到第一页并选中新图
    current.value = 1
    keyword.value = ''
    await load()
    if (props.multiple) {
      selected.value = Array.from(new Set([...selected.value, ...uploaded]))
    } else if (uploaded[0]) {
      selected.value = [uploaded[0]]
    }
  } else if (failed.length) {
    errorMsg.value = failed.join('；')
  }
}

async function removeFile(item: UploadFileItem) {
  const ok = window.confirm(`确定删除该图片？\n${item.path}\n删除后不可恢复。`)
  if (!ok) return
  errorMsg.value = ''
  tipMsg.value = ''
  try {
    await deleteUploadFile(item.path)
    tipMsg.value = '已删除'
    selected.value = selected.value.filter((p) => p !== item.path)
    // 当前页删空了就回退一页，避免停在空白页
    if (items.value.length === 1 && current.value > 1) current.value -= 1
    await load()
  } catch (e) {
    errorMsg.value = (e as { message?: string })?.message ?? '删除失败'
  }
}

function onKeydown(e: KeyboardEvent) {
  if (e.key === 'Escape' && props.modelValue) close()
}

watch(
  () => props.modelValue,
  (visible) => {
    if (visible) {
      selected.value = []
      errorMsg.value = ''
      tipMsg.value = ''
      brokenPaths.value = []
      current.value = 1
      void load()
      window.addEventListener('keydown', onKeydown)
    } else {
      window.removeEventListener('keydown', onKeydown)
    }
  },
)

onBeforeUnmount(() => window.removeEventListener('keydown', onKeydown))
</script>

<template>
  <Teleport to="body">
    <div
      v-if="modelValue"
      class="fixed inset-0 z-[100] flex items-center justify-center bg-slate-900/60 p-4"
      @click.self="close"
    >
      <div
        class="flex max-h-[88vh] w-full max-w-5xl flex-col overflow-hidden rounded-xl bg-white shadow-2xl dark:bg-slate-900"
      >
        <!-- 头部 -->
        <header
          class="flex flex-wrap items-center gap-3 border-b border-slate-200 px-5 py-3 dark:border-slate-700"
        >
          <h2 class="text-sm font-semibold text-slate-900 dark:text-slate-100">{{ title }}</h2>
          <span class="text-xs text-slate-400 dark:text-slate-500">
            共 {{ total }} 张{{ multiple ? ' · 可多选' : '' }}
          </span>

          <div class="ml-auto flex items-center gap-2">
            <input
              v-model="keyword"
              type="text"
              placeholder="按文件名搜索"
              class="w-40 rounded-md border border-slate-300 bg-white px-2.5 py-1.5 text-xs text-slate-900 placeholder:text-slate-400 focus:border-emerald-500 focus:outline-none focus:ring-1 focus:ring-emerald-500 dark:border-slate-600 dark:bg-slate-800 dark:text-slate-100"
              @keyup.enter="onSearch"
            />
            <button
              type="button"
              class="rounded-md border border-slate-300 px-2.5 py-1.5 text-xs text-slate-600 hover:bg-slate-50 dark:border-slate-600 dark:text-slate-300 dark:hover:bg-slate-800"
              @click="onSearch"
            >
              搜索
            </button>
            <button
              type="button"
              class="rounded-md border border-slate-300 px-2.5 py-1.5 text-xs text-slate-600 hover:bg-slate-50 dark:border-slate-600 dark:text-slate-300 dark:hover:bg-slate-800"
              :disabled="loading"
              @click="load"
            >
              刷新
            </button>
            <button
              type="button"
              class="rounded-md bg-emerald-500 px-3 py-1.5 text-xs font-semibold text-white hover:bg-emerald-600 disabled:opacity-60"
              :disabled="uploading"
              @click="triggerUpload"
            >
              {{ uploading ? '上传中…' : '上传图片' }}
            </button>
            <button
              type="button"
              class="rounded-md px-2 py-1 text-lg leading-none text-slate-400 hover:text-slate-600 dark:hover:text-slate-200"
              aria-label="关闭"
              @click="close"
            >
              ×
            </button>
          </div>
          <input
            ref="fileInput"
            type="file"
            accept="image/png,image/jpeg,image/webp,image/gif"
            multiple
            class="hidden"
            @change="onFileChange"
          />
        </header>

        <!-- 提示条 -->
        <div
          v-if="errorMsg || tipMsg || uploading"
          class="border-b border-slate-200 px-5 py-2 text-xs dark:border-slate-700"
        >
          <p v-if="uploading" class="text-slate-500 dark:text-slate-400">{{ uploadProgress }}</p>
          <p v-if="tipMsg" class="text-emerald-600 dark:text-emerald-400">{{ tipMsg }}</p>
          <p v-if="errorMsg" class="text-rose-600 dark:text-rose-400">{{ errorMsg }}</p>
        </div>

        <!-- 内容区 -->
        <div class="flex-1 overflow-y-auto px-5 py-4">
          <div v-if="loading" class="py-16 text-center text-sm text-slate-400 dark:text-slate-500">
            加载中…
          </div>

          <!-- 空状态：明确指引 -->
          <div
            v-else-if="!items.length"
            class="flex flex-col items-center justify-center gap-3 py-16 text-center"
          >
            <svg
              aria-hidden
              class="h-12 w-12 text-slate-300 dark:text-slate-600"
              fill="none"
              stroke="currentColor"
              stroke-width="1.5"
              viewBox="0 0 24 24"
            >
              <rect x="3" y="4" width="18" height="16" rx="2" />
              <circle cx="8.5" cy="9.5" r="1.5" />
              <path d="m4 17 4.5-4.5 3 3L15 12l5 5" stroke-linecap="round" stroke-linejoin="round" />
            </svg>
            <p class="text-sm font-semibold text-slate-600 dark:text-slate-300">
              {{ keyword ? '没有匹配的图片' : '媒体库还没有图片' }}
            </p>
            <p class="max-w-md text-xs leading-relaxed text-slate-400 dark:text-slate-500">
              {{ keyword ? '换个文件名关键词再试，或清空搜索框查看全部。' : '点击右上角「上传图片」从本机选择（jpg / png / webp / gif，单张 ≤5MB，支持多选）；' }}
              <template v-if="!keyword">
                运维也可直接把图片文件拷进服务器的 <code class="font-mono">uploads/</code> 目录后点「刷新」，无需重启容器。
              </template>
            </p>
            <button
              type="button"
              class="mt-1 rounded-md bg-emerald-500 px-4 py-2 text-xs font-semibold text-white hover:bg-emerald-600"
              @click="triggerUpload"
            >
              上传图片
            </button>
          </div>

          <!-- 网格 -->
          <div v-else class="grid grid-cols-2 gap-3 sm:grid-cols-3 md:grid-cols-4 lg:grid-cols-5">
            <div
              v-for="item in items"
              :key="item.path"
              class="group relative overflow-hidden rounded-lg border bg-white text-left transition dark:bg-slate-800"
              :class="
                isSelected(item.path)
                  ? 'border-emerald-500 ring-2 ring-emerald-500/40'
                  : 'border-slate-200 hover:border-emerald-400 dark:border-slate-700'
              "
            >
              <button type="button" class="block w-full" @click="pick(item)">
                <div class="aspect-[4/3] w-full overflow-hidden bg-slate-100 dark:bg-slate-700">
                  <img
                    v-if="!brokenPaths.includes(item.path)"
                    :src="item.path"
                    :alt="item.name"
                    class="h-full w-full object-cover"
                    loading="lazy"
                    @error="brokenPaths.push(item.path)"
                  />
                  <div
                    v-else
                    class="flex h-full w-full items-center justify-center text-[11px] text-rose-500"
                  >
                    文件不可访问
                  </div>
                </div>
                <div class="px-2 py-1.5">
                  <p class="truncate text-[11px] text-slate-600 dark:text-slate-300" :title="item.name">
                    {{ item.name }}
                  </p>
                  <p class="truncate text-[10px] text-slate-400 dark:text-slate-500" :title="item.path">
                    {{ item.sizeText }} · {{ item.lastModified }}
                  </p>
                </div>
              </button>

              <!-- 已选中标记 -->
              <span
                v-if="isSelected(item.path)"
                class="absolute left-1.5 top-1.5 flex h-5 w-5 items-center justify-center rounded-full bg-emerald-500 text-[11px] font-bold text-white"
              >
                ✓
              </span>

              <!-- 删除 -->
              <button
                type="button"
                class="absolute right-1.5 top-1.5 hidden h-5 w-5 items-center justify-center rounded-full bg-slate-900/70 text-[11px] text-white hover:bg-rose-600 group-hover:flex"
                title="删除该图片"
                @click.stop="removeFile(item)"
              >
                ×
              </button>
            </div>
          </div>
        </div>

        <!-- 底部分页 / 操作 -->
        <footer
          class="flex flex-wrap items-center gap-3 border-t border-slate-200 px-5 py-3 dark:border-slate-700"
        >
          <button
            type="button"
            class="rounded-md border border-slate-300 px-2.5 py-1 text-xs text-slate-600 disabled:opacity-40 dark:border-slate-600 dark:text-slate-300"
            :disabled="current <= 1 || loading"
            @click="goPage(current - 1)"
          >
            上一页
          </button>
          <span class="text-xs text-slate-500 dark:text-slate-400">
            第 {{ current }} / {{ pageCount }} 页
          </span>
          <button
            type="button"
            class="rounded-md border border-slate-300 px-2.5 py-1 text-xs text-slate-600 disabled:opacity-40 dark:border-slate-600 dark:text-slate-300"
            :disabled="current >= pageCount || loading"
            @click="goPage(current + 1)"
          >
            下一页
          </button>

          <div class="ml-auto flex items-center gap-2">
            <span v-if="multiple" class="text-xs text-slate-500 dark:text-slate-400">
              已选 {{ selected.length }} 张
            </span>
            <button
              type="button"
              class="rounded-md border border-slate-300 px-3 py-1.5 text-xs text-slate-600 hover:bg-slate-50 dark:border-slate-600 dark:text-slate-300 dark:hover:bg-slate-800"
              @click="close"
            >
              取消
            </button>
            <button
              v-if="multiple"
              type="button"
              class="rounded-md bg-emerald-500 px-3 py-1.5 text-xs font-semibold text-white hover:bg-emerald-600 disabled:opacity-60"
              :disabled="!selected.length"
              @click="confirmSelect"
            >
              确定选择（{{ selected.length }}）
            </button>
          </div>
        </footer>
      </div>
    </div>
  </Teleport>
</template>
