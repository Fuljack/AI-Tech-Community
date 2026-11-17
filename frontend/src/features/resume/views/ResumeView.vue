<script setup lang="ts">
/**
 * 简历页 ResumeView（Task-C009 / F07）
 *  Section 节奏：简历卡(A4 版式) → 导出说明
 *  数据来源：GET /api/profile（个人信息 / 技能 / 教育 / 经历）+ GET /api/projects（亮点项目）
 *  PDF 导出：html2pdf.js 优先，失败降级 window.print()（@media print 兜底样式）
 *
 *  主题（Task-C014）：屏幕上的简历卡跟随暗色主题；
 *  但导出 PDF / 浏览器打印时强制亮色（简历是「白纸」，不该是黑底）——
 *  靠 useThemeStore().withoutDark() 临时摘掉 <html> 上的 .dark 类名实现。
 */
import { computed, onMounted, ref } from 'vue'
import { fetchProfile } from '@/shared/api/profile'
import { fetchProjects } from '@/shared/api/project'
import { useThemeStore } from '@/shared/stores/theme'
import type { Profile, Project, SkillStacks } from '@/types'

const profile = ref<Profile | null>(null)
const projects = ref<Project[]>([])
const loading = ref(true)
const exporting = ref(false)
const themeStore = useThemeStore()

/**
 * TODO（Task-C009 遗留项 R2，本轮明确不补）：
 * 简历「项目经历」目前只取 highlight=1（首页推荐）的项目。
 * 当前 3 个种子项目恰好都是推荐位，所以看不出差别；
 * 一旦某个项目取消推荐，它就会从简历里消失。
 * 后续需确认产品预期：保持只列代表作 / 改成取全部 / 单独维护「简历精选项目」列表。
 * 见 docs/FUNCTION_REQUIREMENTS.md → Task-C009 → 本任务遗留 R2。
 */

/** 导出目标元素，html2pdf 直接抓取它 */
const resumeEl = ref<HTMLElement | null>(null)

onMounted(async () => {
  try {
    const [pRes, projRes] = await Promise.all([
      fetchProfile(),
      // ↑ highlight=1 只取推荐项目，见上方 TODO
      fetchProjects({ highlight: 1, size: 6 }),
    ])
    profile.value = pRes.data
    projects.value = projRes.data?.records ?? []
  } finally {
    loading.value = false
  }
})

const stacks = computed<SkillStacks>(() => ({
  frontend: profile.value?.frontendStack ?? [],
  backend: profile.value?.backendStack ?? [],
  ai: profile.value?.aiStack ?? [],
}))

const stackGroups = computed(() => [
  { label: '前端', items: stacks.value.frontend },
  { label: '后端', items: stacks.value.backend },
  { label: 'AI / LLM', items: stacks.value.ai },
])

const flatStack = (p: Project): string[] => {
  if (!p.techStack) return []
  return [...p.techStack.frontend, ...p.techStack.backend, ...p.techStack.ai]
}

/**
 * 导出 PDF
 * - 优先 html2pdf.js（html2canvas + jsPDF）
 * - 动态 import，失败时降级到浏览器打印
 * - 导出期间临时摘掉 dark 类名，保证导出的是亮色「白纸」简历
 */
const exportPdf = async () => {
  if (!resumeEl.value || exporting.value) return
  const target = resumeEl.value
  exporting.value = true
  try {
    const html2pdf = (await import('html2pdf.js')).default
    await themeStore.withoutDark(async () => {
      await html2pdf().set({
        margin: [10, 10, 10, 10],
        filename: `${profile.value?.name ?? 'resume'}-简历.pdf`,
        image: { type: 'jpeg', quality: 0.98 },
        html2canvas: { scale: 2, useCORS: true, backgroundColor: '#ffffff' },
        jsPDF: { unit: 'mm', format: 'a4', orientation: 'portrait' },
        pagebreak: { mode: ['css', 'legacy'] },
      }).from(target).save()
    })
  } catch (e) {
    console.warn('html2pdf 导出失败，降级为浏览器打印', e)
    window.print()
  } finally {
    exporting.value = false
  }
}
</script>

<template>
  <main class="bg-slate-50 text-slate-900 dark:bg-slate-950 dark:text-slate-100">
    <!-- 顶部操作条（打印时隐藏） -->
    <div class="print:hidden">
      <div class="mx-auto max-w-[1120px] px-6 py-10 sm:px-12">
        <div class="flex flex-wrap items-center justify-between gap-4">
          <div>
            <p class="mb-2 text-sm font-semibold uppercase tracking-[0.18em] text-emerald-600 dark:text-emerald-400">
              Resume
            </p>
            <h1 class="text-3xl font-bold tracking-tight text-slate-900 dark:text-slate-100 sm:text-4xl">
              在线简历
            </h1>
            <p class="mt-3 max-w-2xl text-base text-slate-500 dark:text-slate-400">
              一页式简历，含个人技能、教育背景、工作经历与亮点项目，可导出 A4 PDF。
            </p>
          </div>
          <div class="flex items-center gap-3">
            <RouterLink
              to="/"
              class="inline-flex items-center rounded-md border border-slate-300 px-4 py-2.5 text-sm font-semibold text-slate-700 transition hover:border-emerald-400 hover:text-emerald-600 dark:border-slate-600 dark:text-slate-200 dark:hover:border-emerald-500 dark:hover:text-emerald-400"
            >
              返回首页
            </RouterLink>
            <button
              type="button"
              :disabled="exporting"
              class="inline-flex items-center rounded-md bg-emerald-600 px-5 py-2.5 text-sm font-semibold text-white transition hover:bg-emerald-700 disabled:cursor-not-allowed disabled:opacity-60"
              @click="exportPdf"
            >
              {{ exporting ? '导出中...' : '导出 PDF' }}
            </button>
          </div>
        </div>
      </div>
    </div>

    <!-- 简历正文（A4 版式，打印时以此为准） -->
    <div class="mx-auto max-w-[900px] px-6 pb-24 sm:px-12">
      <div v-if="loading" class="rounded-lg border border-slate-200 bg-white p-12 text-center text-slate-400 dark:border-slate-800 dark:bg-slate-800 dark:text-slate-500">
        加载中...
      </div>

      <article
        v-else-if="profile"
        ref="resumeEl"
        class="resume-sheet rounded-lg border border-slate-200 bg-white p-8 shadow-[0_2px_16px_rgba(15,23,42,0.06)] dark:border-slate-800 dark:bg-slate-800 dark:shadow-[0_2px_16px_rgba(0,0,0,0.35)] sm:p-12"
      >
        <!-- 头部 -->
        <header class="border-b border-slate-200 pb-6 dark:border-slate-700">
          <h2 class="text-3xl font-bold tracking-tight text-slate-900 dark:text-slate-100">
            {{ profile.name }}
          </h2>
          <p class="mt-2 text-lg font-medium text-slate-600 dark:text-slate-300">
            {{ profile.title }}
          </p>
          <p v-if="profile.intro" class="mt-3 max-w-2xl text-sm leading-relaxed text-slate-500 dark:text-slate-400">
            {{ profile.intro }}
          </p>
          <div class="mt-4 flex flex-wrap gap-x-6 gap-y-1 text-sm text-slate-500 dark:text-slate-400">
            <span v-if="profile.location">📍 {{ profile.location }}</span>
            <a v-if="profile.email" :href="`mailto:${profile.email}`" class="hover:text-emerald-600 dark:hover:text-emerald-400">
              ✉ {{ profile.email }}
            </a>
            <a
              v-if="profile.github"
              :href="profile.github"
              target="_blank"
              rel="noreferrer"
              class="hover:text-emerald-600 dark:hover:text-emerald-400"
            >
              ⌨ {{ profile.github }}
            </a>
          </div>
        </header>

        <!-- 技能 -->
        <section class="mt-8">
          <h3 class="resume-h3">技能</h3>
          <div class="grid grid-cols-1 gap-4 sm:grid-cols-3">
            <div v-for="g in stackGroups" :key="g.label">
              <p class="text-xs font-semibold uppercase tracking-[0.12em] text-slate-400 dark:text-slate-500">
                {{ g.label }}
              </p>
              <div class="mt-2 flex flex-wrap gap-1.5">
                <span
                  v-for="t in g.items"
                  :key="t"
                  class="rounded border border-slate-200 bg-slate-50 px-2 py-0.5 text-xs text-slate-600 dark:border-slate-700 dark:bg-slate-700/60 dark:text-slate-300"
                >
                  {{ t }}
                </span>
              </div>
            </div>
          </div>
        </section>

        <!-- 工作经历 -->
        <section v-if="profile.experience?.length" class="mt-8">
          <h3 class="resume-h3">工作经历</h3>
          <div class="space-y-4">
            <div v-for="(e, i) in profile.experience" :key="i" class="resume-item">
              <div class="flex flex-wrap items-baseline justify-between gap-2">
                <p class="text-base font-semibold text-slate-900 dark:text-slate-100">
                  {{ e.role }}
                  <span v-if="e.company" class="font-normal text-slate-500 dark:text-slate-400">· {{ e.company }}</span>
                </p>
                <p v-if="e.period" class="text-sm text-slate-400 dark:text-slate-500">{{ e.period }}</p>
              </div>
              <p v-if="e.desc" class="mt-1.5 text-sm leading-relaxed text-slate-600 dark:text-slate-300">
                {{ e.desc }}
              </p>
            </div>
          </div>
        </section>

        <!-- 教育背景 -->
        <section v-if="profile.education?.length" class="mt-8">
          <h3 class="resume-h3">教育背景</h3>
          <div class="space-y-4">
            <div v-for="(e, i) in profile.education" :key="i" class="resume-item">
              <div class="flex flex-wrap items-baseline justify-between gap-2">
                <p class="text-base font-semibold text-slate-900 dark:text-slate-100">
                  {{ e.school }}
                  <span v-if="e.degree" class="font-normal text-slate-500 dark:text-slate-400">· {{ e.degree }}</span>
                </p>
                <p v-if="e.period" class="text-sm text-slate-400 dark:text-slate-500">{{ e.period }}</p>
              </div>
              <p v-if="e.desc" class="mt-1.5 text-sm leading-relaxed text-slate-600 dark:text-slate-300">
                {{ e.desc }}
              </p>
            </div>
          </div>
        </section>

        <!-- 亮点项目 -->
        <section v-if="projects.length" class="mt-8">
          <h3 class="resume-h3">项目经历</h3>
          <div class="space-y-4">
            <div v-for="p in projects" :key="p.id" class="resume-item">
              <div class="flex flex-wrap items-baseline justify-between gap-2">
                <p class="text-base font-semibold text-slate-900 dark:text-slate-100">
                  {{ p.title }}
                  <span v-if="p.category" class="font-normal text-slate-500 dark:text-slate-400">· {{ p.category }}</span>
                </p>
              </div>
              <p v-if="p.subtitle" class="mt-1 text-sm text-slate-600 dark:text-slate-300">{{ p.subtitle }}</p>
              <div v-if="flatStack(p).length" class="mt-2 flex flex-wrap gap-1.5">
                <span
                  v-for="t in flatStack(p)"
                  :key="t"
                  class="rounded border border-slate-200 bg-slate-50 px-2 py-0.5 text-xs text-slate-600 dark:border-slate-700 dark:bg-slate-700/60 dark:text-slate-300"
                >
                  {{ t }}
                </span>
              </div>
            </div>
          </div>
        </section>
      </article>

      <div v-else class="rounded-lg border border-slate-200 bg-white p-12 text-center text-slate-400 dark:border-slate-800 dark:bg-slate-800 dark:text-slate-500">
        暂无个人信息。
      </div>

      <!-- 打印提示（仅屏幕可见） -->
      <p class="print:hidden mt-6 text-center text-xs text-slate-400 dark:text-slate-500">
        提示：若自动导出失败，浏览器会弹出打印面板，可选择「另存为 PDF」。
      </p>
    </div>
  </main>
</template>

<style scoped>
.resume-h3 {
  margin-bottom: 0.75rem;
  padding-bottom: 0.375rem;
  border-bottom: 1px solid rgb(226 232 240);
  font-size: 1rem;
  font-weight: 600;
  letter-spacing: 0.05em;
  color: rgb(15 23 42);
}

.resume-item {
  padding-left: 0.875rem;
  border-left: 2px solid rgb(209 250 229);
}

/* 暗色模式（Task-C014） */
:global(html.dark) .resume-h3 {
  border-bottom-color: rgb(51 65 85);
  color: rgb(241 245 249);
}
</style>

<!-- 打印兜底样式：不能用 scoped（body / @page 等全局选择器会被加上属性限定而失效） -->
<style>
@media print {
  @page {
    size: A4;
    margin: 14mm 12mm;
  }

  body {
    background: #fff;
  }

  .resume-sheet {
    box-shadow: none !important;
    border: none !important;
    padding: 0 !important;
    /* 打印时始终用亮色纸面，即使当前处于暗色主题 */
    background: #fff !important;
    color: #0f172a !important;
  }

  .resume-item,
  .resume-sheet section {
    break-inside: avoid;
    page-break-inside: avoid;
  }
}
</style>
