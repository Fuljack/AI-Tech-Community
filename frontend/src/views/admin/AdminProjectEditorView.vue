<script setup lang="ts">
/**
 * 项目编辑器（Task-C012 / F09）。
 * 路径：/admin/projects/new 或 /admin/projects/:id/edit
 *
 * 功能：
 *  - 基础信息（标题 / 副标题 / 分类 / 排序 / 状态 / 是否首页推荐）
 *  - 三段式技术栈（frontend / backend / ai）：逗号分隔输入
 *  - 链接（github / demo / blog）
 *  - 截图 Gallery：每行一个 URL，支持增删
 *  - 描述 Markdown 编辑
 *  - 保存 / 删除
 */
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import MarkdownViewer from '@/components/business/MarkdownViewer.vue'
import {
  createAdminProject,
  deleteAdminProject,
  fetchAdminProject,
  updateAdminProject,
  type ProjectSavePayload,
} from '@/api/admin'

const route = useRoute()
const router = useRouter()

const isEdit = computed(() => route.name === 'admin-project-edit')
const editId = computed(() => {
  const v = route.params.id
  return typeof v === 'string' ? Number(v) : null
})

const CATEGORIES = ['Web', 'AI', 'MiniProgram', 'Tool']

interface SkillForm {
  frontend: string
  backend: string
  ai: string
}

interface LinkForm {
  github: string
  demo: string
  blog: string
}

interface FormState {
  title: string
  subtitle: string
  description: string
  cover: string
  category: string
  skills: SkillForm
  galleryText: string
  links: LinkForm
  highlight: number
  sort: number
  status: number
}

function emptyForm(): FormState {
  return {
    title: '',
    subtitle: '',
    description: '## 项目简介\n\n在这里描述这个项目…',
    cover: '',
    category: 'Web',
    skills: { frontend: '', backend: '', ai: '' },
    galleryText: '',
    links: { github: '', demo: '', blog: '' },
    highlight: 0,
    sort: 0,
    status: 1,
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

function splitCsv(text: string): string[] {
  return text.split(/[\n,]+/).map((s) => s.trim()).filter(Boolean)
}

function joinList(list: string[] | undefined): string {
  return list ? list.join('\n') : ''
}

const galleryList = computed(() => splitCsv(form.galleryText))
const previewSkills = computed(() => ({
  frontend: splitCsv(form.skills.frontend),
  backend: splitCsv(form.skills.backend),
  ai: splitCsv(form.skills.ai),
}))

async function loadForEdit() {
  if (!isEdit.value || editId.value == null) return
  loading.value = true
  try {
    const res = await fetchAdminProject(editId.value)
    const p = res.data
    form.title = p.title ?? ''
    form.subtitle = p.subtitle ?? ''
    form.description = p.description ?? ''
    form.cover = p.cover ?? ''
    form.category = p.category ?? 'Web'
    if (p.techStack) {
      form.skills.frontend = joinList(p.techStack.frontend)
      form.skills.backend = joinList(p.techStack.backend)
      form.skills.ai = joinList(p.techStack.ai)
    }
    form.galleryText = joinList(p.gallery)
    if (p.links) {
      form.links.github = p.links.github ?? ''
      form.links.demo = p.links.demo ?? ''
      form.links.blog = p.links.blog ?? ''
    }
    form.highlight = (p as unknown as { highlight?: number }).highlight ?? 0
    form.sort = (p as unknown as { sort?: number }).sort ?? 0
    form.status = (p as unknown as { status?: number }).status ?? 1
  } catch (e) {
    flashError((e as { message?: string })?.message ?? '加载失败')
  } finally {
    loading.value = false
  }
}

function buildPayload(): ProjectSavePayload {
  const links: ProjectSavePayload['links'] = {}
  if (form.links.github.trim()) links.github = form.links.github.trim()
  if (form.links.demo.trim()) links.demo = form.links.demo.trim()
  if (form.links.blog.trim()) links.blog = form.links.blog.trim()
  return {
    title: form.title.trim(),
    subtitle: form.subtitle.trim() || undefined,
    description: form.description,
    cover: form.cover.trim() || undefined,
    category: form.category || undefined,
    techStack: {
      frontend: splitCsv(form.skills.frontend),
      backend: splitCsv(form.skills.backend),
      ai: splitCsv(form.skills.ai),
    },
    gallery: galleryList.value,
    links: Object.keys(links).length ? links : undefined,
    highlight: form.highlight,
    sort: form.sort,
    status: form.status,
  }
}

async function onSave() {
  if (!form.title.trim()) return flashError('标题不能为空')
  saving.value = true
  try {
    const payload = buildPayload()
    if (isEdit.value && editId.value != null) {
      await updateAdminProject(editId.value, payload)
      flashSuccess('已保存')
    } else {
      const res = await createAdminProject(payload)
      flashSuccess('已创建')
      router.replace(`/admin/projects/${res.data.id}/edit`)
    }
  } catch (e) {
    flashError((e as { message?: string })?.message ?? '保存失败')
  } finally {
    saving.value = false
  }
}

async function onDelete() {
  if (!isEdit.value || editId.value == null) return
  if (!confirm('确认删除此项目？此操作不可恢复。')) return
  saving.value = true
  try {
    await deleteAdminProject(editId.value)
    flashSuccess('已删除')
    router.replace('/admin/projects')
  } catch (e) {
    flashError((e as { message?: string })?.message ?? '删除失败')
  } finally {
    saving.value = false
  }
}

function onCancel() {
  router.push('/admin/projects')
}

onMounted(loadForEdit)
</script>

<template>
  <section class="mx-auto max-w-[1400px] px-6 py-6">
    <div class="flex items-center justify-between gap-4 mb-4">
      <div>
        <h1 class="text-xl font-semibold">
          {{ isEdit ? '编辑项目' : '新建项目' }}
        </h1>
        <p class="text-sm text-slate-500 dark:text-slate-400" v-if="isEdit">ID #{{ editId }}</p>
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

    <div v-if="loading" class="py-12 text-center text-slate-400 dark:text-slate-500">加载中…</div>

    <div v-else class="grid grid-cols-1 lg:grid-cols-3 gap-6">
      <!-- 表单 -->
      <div class="lg:col-span-2 space-y-4">
        <div class="rounded-xl border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-800 p-5 space-y-4">
          <h3 class="text-sm font-semibold text-slate-700 dark:text-slate-300">基础信息</h3>

          <label class="block">
            <span class="text-xs text-slate-500 dark:text-slate-400">标题 *</span>
            <input
              v-model="form.title"
              type="text"
              class="mt-1 w-full rounded-md border border-slate-300 bg-white dark:border-slate-600 dark:bg-slate-800 px-3 py-2 text-sm focus:border-emerald-500 focus:outline-none focus:ring-1 focus:ring-emerald-500 text-slate-900 placeholder:text-slate-400 dark:text-slate-100 dark:placeholder:text-slate-500"
            />
          </label>

          <label class="block">
            <span class="text-xs text-slate-500 dark:text-slate-400">副标题</span>
            <input
              v-model="form.subtitle"
              type="text"
              class="mt-1 w-full rounded-md border border-slate-300 bg-white dark:border-slate-600 dark:bg-slate-800 px-3 py-2 text-sm focus:border-emerald-500 focus:outline-none focus:ring-1 focus:ring-emerald-500 text-slate-900 placeholder:text-slate-400 dark:text-slate-100 dark:placeholder:text-slate-500"
              placeholder="Vue3 + Spring Boot + LLM"
            />
          </label>

          <div class="grid grid-cols-3 gap-3">
            <label class="block">
              <span class="text-xs text-slate-500 dark:text-slate-400">分类</span>
              <select
                v-model="form.category"
                class="mt-1 w-full rounded-md border border-slate-300 dark:border-slate-600 px-3 py-2 text-sm bg-white dark:bg-slate-800 focus:border-emerald-500 focus:outline-none focus:ring-1 focus:ring-emerald-500 text-slate-900 placeholder:text-slate-400 dark:text-slate-100 dark:placeholder:text-slate-500"
              >
                <option v-for="c in CATEGORIES" :key="c" :value="c">{{ c }}</option>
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
            <label class="block">
              <span class="text-xs text-slate-500 dark:text-slate-400">状态</span>
              <select
                v-model.number="form.status"
                class="mt-1 w-full rounded-md border border-slate-300 dark:border-slate-600 px-3 py-2 text-sm bg-white dark:bg-slate-800 focus:border-emerald-500 focus:outline-none focus:ring-1 focus:ring-emerald-500 text-slate-900 placeholder:text-slate-400 dark:text-slate-100 dark:placeholder:text-slate-500"
              >
                <option :value="1">显示</option>
                <option :value="0">隐藏</option>
              </select>
            </label>
          </div>

          <label class="block">
            <span class="text-xs text-slate-500 dark:text-slate-400">封面 URL</span>
            <input
              v-model="form.cover"
              type="text"
              class="mt-1 w-full rounded-md border border-slate-300 bg-white dark:border-slate-600 dark:bg-slate-800 px-3 py-2 text-sm focus:border-emerald-500 focus:outline-none focus:ring-1 focus:ring-emerald-500 text-slate-900 placeholder:text-slate-400 dark:text-slate-100 dark:placeholder:text-slate-500"
              placeholder="https://..."
            />
          </label>

          <label class="flex items-center gap-2 text-sm">
            <input v-model="form.highlight" type="checkbox" :true-value="1" :false-value="0" />
            <span class="text-slate-700 dark:text-slate-300">设为首页推荐</span>
          </label>
        </div>

        <!-- 技术栈 -->
        <div class="rounded-xl border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-800 p-5 space-y-3">
          <h3 class="text-sm font-semibold text-slate-700 dark:text-slate-300">技术栈（逗号或换行分隔）</h3>
          <label class="block">
            <span class="text-xs text-slate-500 dark:text-slate-400">前端</span>
            <input
              v-model="form.skills.frontend"
              type="text"
              class="mt-1 w-full rounded-md border border-slate-300 bg-white dark:border-slate-600 dark:bg-slate-800 px-3 py-2 text-sm focus:border-emerald-500 focus:outline-none focus:ring-1 focus:ring-emerald-500 text-slate-900 placeholder:text-slate-400 dark:text-slate-100 dark:placeholder:text-slate-500"
              placeholder="Vue3, TypeScript, Vite"
            />
          </label>
          <label class="block">
            <span class="text-xs text-slate-500 dark:text-slate-400">后端</span>
            <input
              v-model="form.skills.backend"
              type="text"
              class="mt-1 w-full rounded-md border border-slate-300 bg-white dark:border-slate-600 dark:bg-slate-800 px-3 py-2 text-sm focus:border-emerald-500 focus:outline-none focus:ring-1 focus:ring-emerald-500 text-slate-900 placeholder:text-slate-400 dark:text-slate-100 dark:placeholder:text-slate-500"
              placeholder="Spring Boot, MySQL"
            />
          </label>
          <label class="block">
            <span class="text-xs text-slate-500 dark:text-slate-400">AI</span>
            <input
              v-model="form.skills.ai"
              type="text"
              class="mt-1 w-full rounded-md border border-slate-300 bg-white dark:border-slate-600 dark:bg-slate-800 px-3 py-2 text-sm focus:border-emerald-500 focus:outline-none focus:ring-1 focus:ring-emerald-500 text-slate-900 placeholder:text-slate-400 dark:text-slate-100 dark:placeholder:text-slate-500"
              placeholder="LangChain, LLM, RAG"
            />
          </label>
        </div>

        <!-- 链接 -->
        <div class="rounded-xl border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-800 p-5 space-y-3">
          <h3 class="text-sm font-semibold text-slate-700 dark:text-slate-300">外部链接</h3>
          <label class="block">
            <span class="text-xs text-slate-500 dark:text-slate-400">GitHub</span>
            <input v-model="form.links.github" type="text" class="mt-1 w-full rounded-md border border-slate-300 bg-white dark:border-slate-600 dark:bg-slate-800 px-3 py-2 text-sm focus:border-emerald-500 focus:outline-none focus:ring-1 focus:ring-emerald-500 text-slate-900 placeholder:text-slate-400 dark:text-slate-100 dark:placeholder:text-slate-500" />
          </label>
          <label class="block">
            <span class="text-xs text-slate-500 dark:text-slate-400">Demo</span>
            <input v-model="form.links.demo" type="text" class="mt-1 w-full rounded-md border border-slate-300 bg-white dark:border-slate-600 dark:bg-slate-800 px-3 py-2 text-sm focus:border-emerald-500 focus:outline-none focus:ring-1 focus:ring-emerald-500 text-slate-900 placeholder:text-slate-400 dark:text-slate-100 dark:placeholder:text-slate-500" />
          </label>
          <label class="block">
            <span class="text-xs text-slate-500 dark:text-slate-400">关联博客 slug</span>
            <input v-model="form.links.blog" type="text" class="mt-1 w-full rounded-md border border-slate-300 bg-white dark:border-slate-600 dark:bg-slate-800 px-3 py-2 text-sm font-mono focus:border-emerald-500 focus:outline-none focus:ring-1 focus:ring-emerald-500 text-slate-900 placeholder:text-slate-400 dark:text-slate-100 dark:placeholder:text-slate-500" />
          </label>
        </div>

        <!-- 截图 -->
        <div class="rounded-xl border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-800 p-5">
          <h3 class="text-sm font-semibold text-slate-700 dark:text-slate-300 mb-2">截图 URL（每行一个）</h3>
          <textarea
            v-model="form.galleryText"
            rows="4"
            class="w-full rounded-md border border-slate-300 bg-white dark:border-slate-600 dark:bg-slate-800 px-3 py-2 font-mono text-xs focus:border-emerald-500 focus:outline-none focus:ring-1 focus:ring-emerald-500 text-slate-900 placeholder:text-slate-400 dark:text-slate-100 dark:placeholder:text-slate-500"
            placeholder="https://.../1.png&#10;https://.../2.png"
          />
          <p class="mt-2 text-xs text-slate-500 dark:text-slate-400">
            共 {{ galleryList.length }} 张
          </p>
        </div>

        <!-- 描述 Markdown -->
        <div class="rounded-xl border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-800 p-5">
          <h3 class="text-sm font-semibold text-slate-700 dark:text-slate-300 mb-2">项目介绍（Markdown）</h3>
          <textarea
            v-model="form.description"
            rows="14"
            class="w-full rounded-md border border-slate-300 bg-white dark:border-slate-600 dark:bg-slate-800 px-3 py-2 font-mono text-sm leading-relaxed focus:border-emerald-500 focus:outline-none focus:ring-1 focus:ring-emerald-500 text-slate-900 placeholder:text-slate-400 dark:text-slate-100 dark:placeholder:text-slate-500"
          />
        </div>
      </div>

      <!-- 预览 -->
      <div class="rounded-xl border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-800 p-5 sticky top-4 self-start max-h-[calc(100vh-2rem)] overflow-auto">
        <h3 class="text-sm font-semibold text-slate-700 dark:text-slate-300 mb-3">预览</h3>
        <div v-if="form.title" class="mb-3">
          <h2 class="text-2xl font-bold">{{ form.title }}</h2>
          <p v-if="form.subtitle" class="mt-1 text-sm text-slate-500 dark:text-slate-400">{{ form.subtitle }}</p>
        </div>

        <div v-if="previewSkills.frontend.length || previewSkills.backend.length || previewSkills.ai.length" class="space-y-2 mb-4">
          <div v-if="previewSkills.frontend.length">
            <p class="text-xs text-slate-500 dark:text-slate-400">前端</p>
            <div class="flex flex-wrap gap-1 mt-1">
              <span v-for="t in previewSkills.frontend" :key="t" class="rounded bg-cyan-50 dark:bg-cyan-500/15 px-2 py-0.5 text-xs text-cyan-700 dark:text-cyan-300">{{ t }}</span>
            </div>
          </div>
          <div v-if="previewSkills.backend.length">
            <p class="text-xs text-slate-500 dark:text-slate-400">后端</p>
            <div class="flex flex-wrap gap-1 mt-1">
              <span v-for="t in previewSkills.backend" :key="t" class="rounded bg-violet-50 dark:bg-violet-500/15 px-2 py-0.5 text-xs text-violet-700 dark:text-violet-300">{{ t }}</span>
            </div>
          </div>
          <div v-if="previewSkills.ai.length">
            <p class="text-xs text-slate-500 dark:text-slate-400">AI</p>
            <div class="flex flex-wrap gap-1 mt-1">
              <span v-for="t in previewSkills.ai" :key="t" class="rounded bg-emerald-50 dark:bg-emerald-500/15 px-2 py-0.5 text-xs text-emerald-700 dark:text-emerald-300">{{ t }}</span>
            </div>
          </div>
        </div>

        <div class="prose prose-slate max-w-none">
          <MarkdownViewer :source="form.description" />
        </div>
      </div>
    </div>
  </section>
</template>
