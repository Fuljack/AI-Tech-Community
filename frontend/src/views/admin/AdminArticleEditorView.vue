<script setup lang="ts">
/**
 * 文章编辑器（Task-C012 / F09）。
 * 路径：/admin/articles/new 或 /admin/articles/:id/edit
 *
 * 功能：
 *  - 基础信息表单（标题 / slug / 摘要 / 分类 / 标签 / 状态 / 置顶 / 阅读时长 / 封面）
 *  - 左侧 Markdown textarea + 右侧实时预览（复用 MarkdownViewer）
 *  - 保存：新建 / 更新
 *  - 删除：编辑页可用，确认弹窗
 */
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import MarkdownViewer from '@/components/business/MarkdownViewer.vue'
import {
  createAdminArticle,
  deleteAdminArticle,
  fetchAdminArticle,
  updateAdminArticle,
  type ArticleSavePayload,
} from '@/api/admin'

const route = useRoute()
const router = useRouter()

const isEdit = computed(() => route.name === 'admin-article-edit')
const editId = computed(() => {
  const v = route.params.id
  return typeof v === 'string' ? Number(v) : null
})

interface FormState {
  title: string
  slug: string
  summary: string
  content: string
  cover: string
  category: string
  tagsText: string
  readingTime: number | null
  status: number
  top: number
  sort: number
}

const CATEGORIES = ['Frontend', 'Backend', 'AI', 'MiniProgram']

function emptyForm(): FormState {
  return {
    title: '',
    slug: '',
    summary: '',
    content: '# 在这里写正文…\n\n支持 **Markdown**：\n\n- 列表\n- 行内 `code`\n- ```代码块```\n\n## 二级标题\n\n正文段落。',
    cover: '',
    category: 'Frontend',
    tagsText: '',
    readingTime: null,
    status: 1,
    top: 0,
    sort: 0,
  }
}

const form = reactive<FormState>(emptyForm())
const loading = ref(false)
const saving = ref(false)
const errorMsg = ref('')
const successMsg = ref('')

function flashError(msg: string) {
  errorMsg.value = msg
  successMsg.value = ''
  setTimeout(() => (errorMsg.value = ''), 3000)
}
function flashSuccess(msg: string) {
  successMsg.value = msg
  errorMsg.value = ''
  setTimeout(() => (successMsg.value = ''), 2500)
}

function tagsToList(text: string): string[] {
  return text
    .split(',')
    .map((s) => s.trim())
    .filter(Boolean)
}

const previewTags = computed(() => tagsToList(form.tagsText))

async function loadForEdit() {
  if (!isEdit.value || editId.value == null) return
  loading.value = true
  try {
    const res = await fetchAdminArticle(editId.value)
    const a = res.data
    form.title = a.title ?? ''
    form.slug = a.slug ?? ''
    form.summary = a.summary ?? ''
    form.content = a.content ?? ''
    form.cover = a.cover ?? ''
    form.category = a.category ?? 'Frontend'
    form.tagsText = (a.tags ?? []).join(', ')
    form.readingTime = a.readingTime ?? null
    form.status = (a as unknown as { status?: number }).status ?? 1
    form.top = (a as unknown as { top?: number }).top ?? 0
    form.sort = (a as unknown as { sort?: number }).sort ?? 0
  } catch (e) {
    const msg = (e as { message?: string })?.message ?? '加载失败'
    flashError(msg)
  } finally {
    loading.value = false
  }
}

function buildPayload(): ArticleSavePayload {
  return {
    title: form.title.trim(),
    slug: form.slug.trim(),
    summary: form.summary.trim() || undefined,
    content: form.content,
    cover: form.cover.trim() || undefined,
    category: form.category || undefined,
    tags: tagsToList(form.tagsText),
    readingTime: form.readingTime ?? undefined,
    status: form.status,
    top: form.top,
    sort: form.sort,
  }
}

async function onSave() {
  if (!form.title.trim()) return flashError('标题不能为空')
  if (!form.slug.trim()) return flashError('slug 不能为空')
  if (!form.content.trim()) return flashError('正文不能为空')

  saving.value = true
  try {
    const payload = buildPayload()
    if (isEdit.value && editId.value != null) {
      await updateAdminArticle(editId.value, payload)
      flashSuccess('已保存')
    } else {
      const res = await createAdminArticle(payload)
      flashSuccess('已创建')
      // 跳到编辑页
      router.replace(`/admin/articles/${res.data.id}/edit`)
    }
  } catch (e) {
    flashError((e as { message?: string })?.message ?? '保存失败')
  } finally {
    saving.value = false
  }
}

async function onDelete() {
  if (!isEdit.value || editId.value == null) return
  if (!confirm('确认删除这篇文章？此操作不可恢复。')) return
  saving.value = true
  try {
    await deleteAdminArticle(editId.value)
    flashSuccess('已删除')
    router.replace('/admin/articles')
  } catch (e) {
    flashError((e as { message?: string })?.message ?? '删除失败')
  } finally {
    saving.value = false
  }
}

function onCancel() {
  router.push('/admin/articles')
}

// 自动从 title 生成 slug（仅新建）
watch(
  () => form.title,
  (t) => {
    if (isEdit.value) return
    if (form.slug) return
    form.slug = t
      .toLowerCase()
      .trim()
      .replace(/[^a-z0-9\u4e00-\u9fa5]+/g, '-')
      .replace(/^-+|-+$/g, '')
      .slice(0, 60)
  },
)

onMounted(loadForEdit)
</script>

<template>
  <section class="mx-auto max-w-[1400px] px-6 py-6">
    <!-- 顶栏 -->
    <div class="flex items-center justify-between gap-4 mb-4">
      <div>
        <h1 class="text-xl font-semibold">
          {{ isEdit ? '编辑文章' : '新建文章' }}
        </h1>
        <p class="text-sm text-slate-500 dark:text-slate-400" v-if="isEdit">
          ID #{{ editId }}
        </p>
      </div>
      <div class="flex items-center gap-2">
        <button
          v-if="isEdit"
          class="rounded-md border border-rose-300 dark:border-rose-500/40 text-rose-600 dark:text-rose-400 px-3 py-1.5 text-sm hover:bg-rose-50 hover:bg-rose-500/10 transition disabled:opacity-50"
          :disabled="saving"
          @click="onDelete"
        >
          删除
        </button>
        <button
          class="rounded-md border border-slate-300 dark:border-slate-600 px-3 py-1.5 text-sm hover:bg-slate-100 hover:bg-slate-700 transition"
          @click="onCancel"
        >
          取消
        </button>
        <button
          class="rounded-md bg-emerald-500 text-white px-4 py-1.5 text-sm hover:bg-emerald-600 transition disabled:opacity-50"
          :disabled="saving"
          @click="onSave"
        >
          {{ saving ? '保存中…' : '保存' }}
        </button>
      </div>
    </div>

    <!-- 错误 / 成功 toast -->
    <div
      v-if="errorMsg"
      class="mb-4 rounded-md border border-rose-200 dark:border-rose-500/40 bg-rose-50 dark:bg-rose-500/10 px-4 py-2 text-sm text-rose-700 dark:text-rose-300"
    >
      {{ errorMsg }}
    </div>
    <div
      v-if="successMsg"
      class="mb-4 rounded-md border border-emerald-200 dark:border-emerald-500/30 bg-emerald-50 dark:bg-emerald-500/15 px-4 py-2 text-sm text-emerald-700 dark:text-emerald-300"
    >
      {{ successMsg }}
    </div>

    <!-- 加载占位 -->
    <div v-if="loading" class="py-12 text-center text-slate-400 dark:text-slate-500">加载中…</div>

    <!-- 主区：左侧表单 + 右侧预览 -->
    <div v-else class="grid grid-cols-1 lg:grid-cols-2 gap-6">
      <!-- 表单 + 编辑 -->
      <div class="space-y-4">
        <div class="rounded-xl border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-800 p-5 space-y-4">
          <h3 class="text-sm font-semibold text-slate-700 dark:text-slate-300">基础信息</h3>

          <label class="block">
            <span class="text-xs text-slate-500 dark:text-slate-400">标题 *</span>
            <input
              v-model="form.title"
              type="text"
              class="mt-1 w-full rounded-md border border-slate-300 bg-white dark:border-slate-600 dark:bg-slate-800 px-3 py-2 text-sm focus:border-emerald-500 focus:outline-none focus:ring-1 focus:ring-emerald-500 text-slate-900 placeholder:text-slate-400 dark:text-slate-100 dark:placeholder:text-slate-500"
              placeholder="文章标题"
            />
          </label>

          <label class="block">
            <span class="text-xs text-slate-500 dark:text-slate-400">Slug *（URL 别名，唯一）</span>
            <input
              v-model="form.slug"
              type="text"
              class="mt-1 w-full rounded-md border border-slate-300 bg-white dark:border-slate-600 dark:bg-slate-800 px-3 py-2 text-sm font-mono focus:border-emerald-500 focus:outline-none focus:ring-1 focus:ring-emerald-500 text-slate-900 placeholder:text-slate-400 dark:text-slate-100 dark:placeholder:text-slate-500"
              placeholder="article-slug"
            />
          </label>

          <label class="block">
            <span class="text-xs text-slate-500 dark:text-slate-400">摘要</span>
            <textarea
              v-model="form.summary"
              rows="2"
              class="mt-1 w-full rounded-md border border-slate-300 bg-white dark:border-slate-600 dark:bg-slate-800 px-3 py-2 text-sm focus:border-emerald-500 focus:outline-none focus:ring-1 focus:ring-emerald-500 text-slate-900 placeholder:text-slate-400 dark:text-slate-100 dark:placeholder:text-slate-500"
              placeholder="一句话简介，会出现在列表卡片"
            />
          </label>

          <div class="grid grid-cols-2 gap-3">
            <label class="block">
              <span class="text-xs text-slate-500 dark:text-slate-400">分类</span>
              <select
                v-model="form.category"
                class="mt-1 w-full rounded-md border border-slate-300 dark:border-slate-600 px-3 py-2 text-sm bg-white dark:bg-slate-800 focus:border-emerald-500 focus:outline-none focus:ring-1 focus:ring-emerald-500 text-slate-900 placeholder:text-slate-400 dark:text-slate-100 dark:placeholder:text-slate-500"
              >
                <option v-for="c in CATEGORIES" :key="c" :value="c">
                  {{ c }}
                </option>
              </select>
            </label>

            <label class="block">
              <span class="text-xs text-slate-500 dark:text-slate-400">阅读时长（分钟）</span>
              <input
                v-model.number="form.readingTime"
                type="number"
                min="0"
                class="mt-1 w-full rounded-md border border-slate-300 bg-white dark:border-slate-600 dark:bg-slate-800 px-3 py-2 text-sm focus:border-emerald-500 focus:outline-none focus:ring-1 focus:ring-emerald-500 text-slate-900 placeholder:text-slate-400 dark:text-slate-100 dark:placeholder:text-slate-500"
              />
            </label>
          </div>

          <label class="block">
            <span class="text-xs text-slate-500 dark:text-slate-400">标签（逗号分隔）</span>
            <input
              v-model="form.tagsText"
              type="text"
              class="mt-1 w-full rounded-md border border-slate-300 bg-white dark:border-slate-600 dark:bg-slate-800 px-3 py-2 text-sm focus:border-emerald-500 focus:outline-none focus:ring-1 focus:ring-emerald-500 text-slate-900 placeholder:text-slate-400 dark:text-slate-100 dark:placeholder:text-slate-500"
              placeholder="Vue3, TypeScript, AI"
            />
            <p v-if="previewTags.length" class="mt-2 flex flex-wrap gap-1">
              <span
                v-for="t in previewTags"
                :key="t"
                class="rounded-md bg-emerald-50 dark:bg-emerald-500/15 px-2 py-0.5 text-xs text-emerald-700 dark:text-emerald-300"
              >
                {{ t }}
              </span>
            </p>
          </label>

          <label class="block">
            <span class="text-xs text-slate-500 dark:text-slate-400">封面 URL</span>
            <input
              v-model="form.cover"
              type="text"
              class="mt-1 w-full rounded-md border border-slate-300 bg-white dark:border-slate-600 dark:bg-slate-800 px-3 py-2 text-sm focus:border-emerald-500 focus:outline-none focus:ring-1 focus:ring-emerald-500 text-slate-900 placeholder:text-slate-400 dark:text-slate-100 dark:placeholder:text-slate-500"
              placeholder="https://..."
            />
          </label>

          <div class="grid grid-cols-3 gap-3">
            <label class="block">
              <span class="text-xs text-slate-500 dark:text-slate-400">状态</span>
              <select
                v-model.number="form.status"
                class="mt-1 w-full rounded-md border border-slate-300 dark:border-slate-600 px-3 py-2 text-sm bg-white dark:bg-slate-800 focus:border-emerald-500 focus:outline-none focus:ring-1 focus:ring-emerald-500 text-slate-900 placeholder:text-slate-400 dark:text-slate-100 dark:placeholder:text-slate-500"
              >
                <option :value="1">已发布</option>
                <option :value="0">草稿</option>
              </select>
            </label>
            <label class="block">
              <span class="text-xs text-slate-500 dark:text-slate-400">置顶</span>
              <select
                v-model.number="form.top"
                class="mt-1 w-full rounded-md border border-slate-300 dark:border-slate-600 px-3 py-2 text-sm bg-white dark:bg-slate-800 focus:border-emerald-500 focus:outline-none focus:ring-1 focus:ring-emerald-500 text-slate-900 placeholder:text-slate-400 dark:text-slate-100 dark:placeholder:text-slate-500"
              >
                <option :value="0">否</option>
                <option :value="1">是</option>
              </select>
            </label>
            <label class="block">
              <span class="text-xs text-slate-500 dark:text-slate-400">排序权重</span>
              <input
                v-model.number="form.sort"
                type="number"
                class="mt-1 w-full rounded-md border border-slate-300 bg-white dark:border-slate-600 dark:bg-slate-800 px-3 py-2 text-sm focus:border-emerald-500 focus:outline-none focus:ring-1 focus:ring-emerald-500 text-slate-900 placeholder:text-slate-400 dark:text-slate-100 dark:placeholder:text-slate-500"
              />
            </label>
          </div>
        </div>

        <!-- Markdown 编辑 -->
        <div class="rounded-xl border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-800 p-5">
          <h3 class="text-sm font-semibold text-slate-700 dark:text-slate-300 mb-2">Markdown 正文 *</h3>
          <textarea
            v-model="form.content"
            rows="22"
            class="w-full rounded-md border border-slate-300 bg-white dark:border-slate-600 dark:bg-slate-800 px-3 py-2 font-mono text-sm leading-relaxed focus:border-emerald-500 focus:outline-none focus:ring-1 focus:ring-emerald-500 text-slate-900 placeholder:text-slate-400 dark:text-slate-100 dark:placeholder:text-slate-500"
            placeholder="# 标题…"
          />
        </div>
      </div>

      <!-- 实时预览 -->
      <div class="rounded-xl border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-800 p-5 sticky top-4 self-start max-h-[calc(100vh-2rem)] overflow-auto">
        <h3 class="text-sm font-semibold text-slate-700 dark:text-slate-300 mb-3">实时预览</h3>
        <div v-if="form.title" class="mb-4">
          <h2 class="text-2xl font-bold">{{ form.title }}</h2>
          <p class="mt-1 text-xs text-slate-500 dark:text-slate-400 font-mono">
            /blog/{{ form.slug }}
          </p>
          <p v-if="form.summary" class="mt-2 text-sm text-slate-600 dark:text-slate-300">{{ form.summary }}</p>
        </div>
        <div class="prose prose-slate max-w-none prose-headings:scroll-mt-20">
          <MarkdownViewer :source="form.content" />
        </div>
      </div>
    </div>
  </section>
</template>
