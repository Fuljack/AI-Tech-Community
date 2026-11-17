<script setup lang="ts">
/**
 * 管理端项目列表（Task-C012）。
 *  - 关键字搜索
 *  - 状态筛选
 *  - 分页
 *  - 行内：编辑 / 删除
 */
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import {
  deleteAdminProject,
  fetchAdminProjects,
  type AdminProjectItem,
} from '@/admin/api/admin'

const router = useRouter()
const list = ref<AdminProjectItem[]>([])
const total = ref(0)
const loading = ref(false)
const errorMsg = ref('')

const filter = reactive({
  keyword: '',
  status: '' as '' | '0' | '1',
  current: 1,
  size: 10,
})

const STATUS_OPTIONS: { value: '' | '0' | '1'; label: string }[] = [
  { value: '', label: '全部' },
  { value: '1', label: '显示' },
  { value: '0', label: '隐藏' },
]

async function load() {
  loading.value = true
  errorMsg.value = ''
  try {
    const res = await fetchAdminProjects({
      current: filter.current,
      size: filter.size,
      keyword: filter.keyword.trim() || undefined,
      status: filter.status === '' ? undefined : Number(filter.status),
    })
    list.value = res.data.records
    total.value = res.data.total
  } catch (e) {
    errorMsg.value = (e as { message?: string })?.message ?? '加载失败'
  } finally {
    loading.value = false
  }
}

async function onDelete(item: AdminProjectItem) {
  if (!confirm(`确认删除项目「${item.title}」？此操作不可恢复。`)) return
  try {
    await deleteAdminProject(item.id)
    await load()
  } catch (e) {
    errorMsg.value = (e as { message?: string })?.message ?? '删除失败'
  }
}

function goEdit(item: AdminProjectItem) {
  router.push(`/admin/projects/${item.id}/edit`)
}
function goNew() {
  router.push('/admin/projects/new')
}

const totalPages = computed(() =>
  Math.max(1, Math.ceil(total.value / filter.size)),
)

watch(
  () => [filter.keyword, filter.status],
  () => {
    filter.current = 1
    load()
  },
)

onMounted(load)
</script>

<template>
  <section class="mx-auto max-w-[1200px] px-6 py-6">
    <div class="flex items-center justify-between gap-4 mb-4">
      <h1 class="text-xl font-semibold">项目管理</h1>
      <button
        class="rounded-md bg-emerald-500 text-white px-4 py-1.5 text-sm hover:bg-emerald-600 transition"
        @click="goNew"
      >
        + 新建项目
      </button>
    </div>

    <div class="flex flex-wrap items-center gap-3 mb-4">
      <input
        v-model="filter.keyword"
        type="text"
        placeholder="搜索标题 / 副标题 / 描述…"
        class="rounded-md border border-slate-300 bg-white dark:border-slate-600 dark:bg-slate-800 px-3 py-1.5 text-sm w-72 focus:border-emerald-500 focus:outline-none focus:ring-1 focus:ring-emerald-500 text-slate-900 placeholder:text-slate-400 dark:text-slate-100 dark:placeholder:text-slate-500"
      />
      <div class="flex rounded-md border border-slate-300 bg-white dark:border-slate-600 dark:bg-slate-800 overflow-hidden text-sm">
        <button
          v-for="opt in STATUS_OPTIONS"
          :key="opt.value"
          class="px-3 py-1.5 transition"
          :class="
            filter.status === opt.value
              ? 'bg-emerald-500 text-white'
              : 'bg-white dark:bg-slate-800 text-slate-600 dark:text-slate-300 hover:bg-slate-100 hover:bg-slate-700'
          "
          @click="filter.status = opt.value"
        >
          {{ opt.label }}
        </button>
      </div>
      <span class="ml-auto text-xs text-slate-500 dark:text-slate-400">共 {{ total }} 条</span>
    </div>

    <div
      v-if="errorMsg"
      class="mb-4 rounded-md border border-rose-200 dark:border-rose-500/40 bg-rose-50 dark:bg-rose-500/10 px-4 py-2 text-sm text-rose-700 dark:text-rose-300"
    >
      {{ errorMsg }}
    </div>

    <div class="rounded-xl border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-800 overflow-hidden">
      <table class="w-full text-sm">
        <thead class="bg-slate-50 dark:bg-slate-900/60 text-slate-500 dark:text-slate-400 text-xs uppercase tracking-wider">
          <tr>
            <th class="text-left px-4 py-2.5 font-medium w-2/5">标题</th>
            <th class="text-left px-4 py-2.5 font-medium">分类</th>
            <th class="text-left px-4 py-2.5 font-medium">技术栈</th>
            <th class="text-left px-4 py-2.5 font-medium">推荐</th>
            <th class="text-left px-4 py-2.5 font-medium">状态</th>
            <th class="text-left px-4 py-2.5 font-medium">更新时间</th>
            <th class="text-right px-4 py-2.5 font-medium">操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-if="loading">
            <td colspan="7" class="px-4 py-12 text-center text-slate-400 dark:text-slate-500">加载中…</td>
          </tr>
          <tr v-else-if="!list.length">
            <td colspan="7" class="px-4 py-12 text-center text-slate-400 dark:text-slate-500">
              暂无项目，点右上角「新建项目」开始
            </td>
          </tr>
          <tr
            v-for="item in list"
            :key="item.id"
            class="border-t border-slate-100 dark:border-slate-800 hover:bg-slate-50 hover:bg-slate-900/60 transition"
          >
            <td class="px-4 py-3">
              <div class="font-medium text-slate-900 dark:text-slate-100">{{ item.title }}</div>
              <div v-if="item.subtitle" class="text-xs text-slate-400 dark:text-slate-500 mt-0.5">
                {{ item.subtitle }}
              </div>
            </td>
            <td class="px-4 py-3 text-slate-600 dark:text-slate-300">{{ item.category ?? '—' }}</td>
            <td class="px-4 py-3">
              <div class="flex flex-wrap gap-1">
                <span
                  v-for="t in item.techStack?.frontend ?? []"
                  :key="'f-' + t"
                  class="rounded bg-cyan-50 dark:bg-cyan-500/15 px-1.5 py-0.5 text-xs text-cyan-700 dark:text-cyan-300"
                >
                  {{ t }}
                </span>
                <span
                  v-for="t in item.techStack?.backend ?? []"
                  :key="'b-' + t"
                  class="rounded bg-violet-50 dark:bg-violet-500/15 px-1.5 py-0.5 text-xs text-violet-700 dark:text-violet-300"
                >
                  {{ t }}
                </span>
                <span
                  v-for="t in item.techStack?.ai ?? []"
                  :key="'a-' + t"
                  class="rounded bg-emerald-50 dark:bg-emerald-500/15 px-1.5 py-0.5 text-xs text-emerald-700 dark:text-emerald-300"
                >
                  {{ t }}
                </span>
              </div>
            </td>
            <td class="px-4 py-3">
              <span
                v-if="item.highlight"
                class="rounded bg-amber-50 dark:bg-amber-500/15 px-2 py-0.5 text-xs text-amber-700"
              >
                ★ 推荐
              </span>
              <span v-else class="text-slate-400 dark:text-slate-500 text-xs">—</span>
            </td>
            <td class="px-4 py-3">
              <span
                class="rounded px-2 py-0.5 text-xs"
                :class="
                  item.status === 1
                    ? 'bg-emerald-50 dark:bg-emerald-500/15 text-emerald-700 dark:text-emerald-300'
                    : 'bg-slate-100 dark:bg-slate-700 text-slate-600 dark:text-slate-300'
                "
              >
                {{ item.status === 1 ? '显示' : '隐藏' }}
              </span>
            </td>
            <td class="px-4 py-3 text-slate-500 dark:text-slate-400 text-xs">{{ item.updateTime || item.createTime || '—' }}</td>
            <td class="px-4 py-3 text-right whitespace-nowrap">
              <button class="text-emerald-600 dark:text-emerald-400 hover:underline mr-3" @click="goEdit(item)">编辑</button>
              <button class="text-rose-600 dark:text-rose-400 hover:underline" @click="onDelete(item)">删除</button>
            </td>
          </tr>
        </tbody>
      </table>
    </div>

    <div v-if="total > filter.size" class="mt-4 flex items-center justify-end gap-2 text-sm">
      <button
        class="rounded border border-slate-300 dark:border-slate-600 px-3 py-1 disabled:opacity-50 hover:bg-slate-100 hover:bg-slate-700 transition"
        :disabled="filter.current <= 1"
        @click="filter.current--; load()"
      >
        上一页
      </button>
      <span class="text-slate-500 dark:text-slate-400">第 {{ filter.current }} / {{ totalPages }} 页</span>
      <button
        class="rounded border border-slate-300 dark:border-slate-600 px-3 py-1 disabled:opacity-50 hover:bg-slate-100 hover:bg-slate-700 transition"
        :disabled="filter.current >= totalPages"
        @click="filter.current++; load()"
      >
        下一页
      </button>
    </div>
  </section>
</template>
