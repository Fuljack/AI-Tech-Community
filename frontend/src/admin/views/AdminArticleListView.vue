<script setup lang="ts">
/**
 * 管理端文章列表（Task-C012）。
 *  - 关键字搜索
 *  - 状态筛选（全部 / 草稿 / 已发布）
 *  - 分页
 *  - 行内操作：编辑 / 删除
 */
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import {
  deleteAdminArticle,
  fetchAdminArticles,
  type AdminArticleItem,
} from '@/admin/api/admin'

const router = useRouter()
const list = ref<AdminArticleItem[]>([])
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
  { value: '1', label: '已发布' },
  { value: '0', label: '草稿' },
]

async function load() {
  loading.value = true
  errorMsg.value = ''
  try {
    const res = await fetchAdminArticles({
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

async function onDelete(item: AdminArticleItem) {
  if (!confirm(`确认删除文章「${item.title}」？此操作不可恢复。`)) return
  try {
    await deleteAdminArticle(item.id)
    await load()
  } catch (e) {
    errorMsg.value = (e as { message?: string })?.message ?? '删除失败'
  }
}

function goEdit(item: AdminArticleItem) {
  router.push(`/admin/articles/${item.id}/edit`)
}
function goNew() {
  router.push('/admin/articles/new')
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
      <h1 class="text-xl font-semibold">文章管理</h1>
      <button
        class="rounded-md bg-emerald-500 text-white px-4 py-1.5 text-sm hover:bg-emerald-600 transition"
        @click="goNew"
      >
        + 新建文章
      </button>
    </div>

    <!-- 筛选 -->
    <div class="flex flex-wrap items-center gap-3 mb-4">
      <input
        v-model="filter.keyword"
        type="text"
        placeholder="搜索标题 / 摘要 / 标签…"
        class="rounded-md border border-slate-300 bg-white px-3 py-1.5 text-sm text-slate-900 placeholder:text-slate-400 w-72 focus:border-emerald-500 focus:outline-none focus:ring-1 focus:ring-emerald-500 dark:border-slate-600 dark:bg-slate-800 dark:text-slate-100 dark:placeholder:text-slate-500"
      />
      <div class="flex rounded-md border border-slate-300 overflow-hidden text-sm dark:border-slate-600">
        <button
          v-for="opt in STATUS_OPTIONS"
          :key="opt.value"
          class="px-3 py-1.5 transition"
          :class="
            filter.status === opt.value
              ? 'bg-emerald-500 text-white'
              : 'bg-white text-slate-600 hover:bg-slate-100 dark:bg-slate-800 dark:text-slate-300 dark:hover:bg-slate-700'
          "
          @click="filter.status = opt.value"
        >
          {{ opt.label }}
        </button>
      </div>
      <span class="ml-auto text-xs text-slate-500 dark:text-slate-400">共 {{ total }} 条</span>
    </div>

    <div v-if="errorMsg" class="mb-4 rounded-md border border-rose-200 bg-rose-50 px-4 py-2 text-sm text-rose-700 dark:border-rose-500/40 dark:bg-rose-500/10 dark:text-rose-300">
      {{ errorMsg }}
    </div>

    <!-- 表格 -->
    <div class="rounded-xl border border-slate-200 bg-white overflow-hidden dark:border-slate-800 dark:bg-slate-800">
      <table class="w-full text-sm">
        <thead class="bg-slate-50 text-slate-500 text-xs uppercase tracking-wider dark:bg-slate-900/60 dark:text-slate-400">
          <tr>
            <th class="text-left px-4 py-2.5 font-medium w-2/5">标题</th>
            <th class="text-left px-4 py-2.5 font-medium">分类</th>
            <th class="text-left px-4 py-2.5 font-medium">标签</th>
            <th class="text-left px-4 py-2.5 font-medium">状态</th>
            <th class="text-left px-4 py-2.5 font-medium">浏览量</th>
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
              暂无文章，点右上角「新建文章」开始
            </td>
          </tr>
          <tr
            v-for="item in list"
            :key="item.id"
            class="border-t border-slate-100 hover:bg-slate-50 transition dark:border-slate-800 dark:hover:bg-slate-700/40"
          >
            <td class="px-4 py-3">
              <div class="font-medium text-slate-900 dark:text-slate-100">{{ item.title }}</div>
              <div class="text-xs text-slate-400 dark:text-slate-500 font-mono mt-0.5">
                /blog/{{ item.slug }}
              </div>
            </td>
            <td class="px-4 py-3 text-slate-600 dark:text-slate-300">{{ item.category ?? '—' }}</td>
            <td class="px-4 py-3">
              <div class="flex flex-wrap gap-1">
                <span
                  v-for="t in item.tags ?? []"
                  :key="t"
                  class="rounded bg-slate-100 px-1.5 py-0.5 text-xs text-slate-600 dark:bg-slate-700 dark:text-slate-300"
                >
                  {{ t }}
                </span>
              </div>
            </td>
            <td class="px-4 py-3">
              <span
                class="rounded px-2 py-0.5 text-xs"
                :class="
                  item.status === 1
                    ? 'bg-emerald-50 text-emerald-700 dark:bg-emerald-500/15 dark:text-emerald-300'
                    : 'bg-slate-100 text-slate-600 dark:bg-slate-700 dark:text-slate-300'
                "
              >
                {{ item.status === 1 ? '已发布' : '草稿' }}
              </span>
              <span
                v-if="item.top"
                class="ml-1 rounded bg-amber-50 px-2 py-0.5 text-xs text-amber-700 dark:bg-amber-500/15 dark:text-amber-300"
              >
                置顶
              </span>
            </td>
            <td class="px-4 py-3 text-slate-600 dark:text-slate-300 tabular-nums">{{ item.viewCount ?? 0 }}</td>
            <td class="px-4 py-3 text-slate-500 dark:text-slate-400 text-xs">{{ item.updateTime || item.createTime || '—' }}</td>
            <td class="px-4 py-3 text-right whitespace-nowrap">
              <button
                class="text-emerald-600 hover:underline mr-3 dark:text-emerald-400"
                @click="goEdit(item)"
              >
                编辑
              </button>
              <button
                class="text-rose-600 hover:underline dark:text-rose-400"
                @click="onDelete(item)"
              >
                删除
              </button>
            </td>
          </tr>
        </tbody>
      </table>
    </div>

    <!-- 分页 -->
    <div v-if="total > filter.size" class="mt-4 flex items-center justify-end gap-2 text-sm">
      <button
        class="rounded border border-slate-300 px-3 py-1 disabled:opacity-50 hover:bg-slate-100 transition dark:border-slate-600 dark:hover:bg-slate-700"
        :disabled="filter.current <= 1"
        @click="filter.current--; load()"
      >
        上一页
      </button>
      <span class="text-slate-500 dark:text-slate-400">
        第 {{ filter.current }} / {{ totalPages }} 页
      </span>
      <button
        class="rounded border border-slate-300 px-3 py-1 disabled:opacity-50 hover:bg-slate-100 transition dark:border-slate-600 dark:hover:bg-slate-700"
        :disabled="filter.current >= totalPages"
        @click="filter.current++; load()"
      >
        下一页
      </button>
    </div>
  </section>
</template>
