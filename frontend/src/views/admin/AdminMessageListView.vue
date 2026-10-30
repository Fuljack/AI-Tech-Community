<script setup lang="ts">
/**
 * 管理端留言管理（Task-C010）。
 *  - 全部留言列表（可见 / 隐藏）
 *  - 关键字搜索（昵称 / 内容）
 *  - 显示 / 隐藏切换
 */
import { computed, onMounted, reactive, ref, watch } from 'vue'
import {
  fetchAdminMessages,
  updateAdminMessageStatus,
  type AdminMessageItem,
} from '@/api/admin'

const list = ref<AdminMessageItem[]>([])
const total = ref(0)
const loading = ref(false)
const errorMsg = ref('')

const filter = reactive({
  keyword: '',
  status: '' as '' | '0' | '1',
  current: 1,
  size: 20,
})

const STATUS_OPTIONS: { value: '' | '0' | '1'; label: string }[] = [
  { value: '', label: '全部' },
  { value: '1', label: '显示中' },
  { value: '0', label: '已隐藏' },
]

const TARGET_LABEL: Record<string, string> = {
  home: '首页',
  article: '文章',
}

async function load() {
  loading.value = true
  errorMsg.value = ''
  try {
    const res = await fetchAdminMessages({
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

async function toggleStatus(item: AdminMessageItem) {
  const next = item.status === 1 ? 0 : 1
  try {
    await updateAdminMessageStatus(item.id, next)
    item.status = next
  } catch (e) {
    errorMsg.value = (e as { message?: string })?.message ?? '操作失败'
  }
}

const totalPages = computed(() => Math.max(1, Math.ceil(total.value / filter.size)))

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
    <div class="mb-4 flex items-center justify-between gap-4">
      <h1 class="text-xl font-semibold">留言管理</h1>
      <span class="text-xs text-slate-500">共 {{ total }} 条</span>
    </div>

    <!-- 筛选 -->
    <div class="mb-4 flex flex-wrap items-center gap-3">
      <input
        v-model="filter.keyword"
        type="text"
        placeholder="搜索昵称 / 内容…"
        class="w-72 rounded-md border border-slate-300 px-3 py-1.5 text-sm focus:border-emerald-500 focus:outline-none focus:ring-1 focus:ring-emerald-500"
      />
      <div class="flex overflow-hidden rounded-md border border-slate-300 text-sm">
        <button
          v-for="opt in STATUS_OPTIONS"
          :key="opt.value"
          class="px-3 py-1.5 transition"
          :class="
            filter.status === opt.value
              ? 'bg-emerald-500 text-white'
              : 'bg-white text-slate-600 hover:bg-slate-100'
          "
          @click="filter.status = opt.value"
        >
          {{ opt.label }}
        </button>
      </div>
    </div>

    <div
      v-if="errorMsg"
      class="mb-4 rounded-md border border-rose-200 bg-rose-50 px-4 py-2 text-sm text-rose-700"
    >
      {{ errorMsg }}
    </div>

    <!-- 列表 -->
    <div class="overflow-hidden rounded-xl border border-slate-200 bg-white">
      <table class="w-full text-sm">
        <thead class="bg-slate-50 text-xs uppercase tracking-wider text-slate-500">
          <tr>
            <th class="px-4 py-2.5 text-left font-medium">访客</th>
            <th class="px-4 py-2.5 text-left font-medium">内容</th>
            <th class="px-4 py-2.5 text-left font-medium">留言位置</th>
            <th class="px-4 py-2.5 text-left font-medium">IP</th>
            <th class="px-4 py-2.5 text-left font-medium">时间</th>
            <th class="px-4 py-2.5 text-right font-medium">操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-if="loading">
            <td colspan="6" class="px-4 py-12 text-center text-slate-400">加载中…</td>
          </tr>
          <tr v-else-if="!list.length">
            <td colspan="6" class="px-4 py-12 text-center text-slate-400">暂无留言</td>
          </tr>
          <tr
            v-for="item in list"
            :key="item.id"
            class="border-t border-slate-100 transition hover:bg-slate-50"
          >
            <td class="px-4 py-3 align-top">
              <div class="font-medium text-slate-900">{{ item.nickname }}</div>
              <div v-if="item.email" class="mt-0.5 text-xs text-slate-400">
                {{ item.email }}
              </div>
            </td>
            <td class="max-w-md px-4 py-3 align-top">
              <p class="whitespace-pre-wrap break-words text-slate-700">
                {{ item.content }}
              </p>
            </td>
            <td class="px-4 py-3 align-top text-slate-600">
              {{ TARGET_LABEL[item.targetType ?? ''] ?? item.targetType }}
              <span v-if="item.targetType === 'article' && item.targetId" class="text-slate-400">
                #{{ item.targetId }}
              </span>
            </td>
            <td class="px-4 py-3 align-top font-mono text-xs text-slate-500">
              {{ item.ip ?? '—' }}
            </td>
            <td class="px-4 py-3 align-top text-xs text-slate-500">
              {{ item.createTime ?? '—' }}
            </td>
            <td class="px-4 py-3 text-right align-top whitespace-nowrap">
              <button
                class="mr-3"
                :class="item.status === 1 ? 'text-slate-500 hover:underline' : 'text-emerald-600 hover:underline'"
                @click="toggleStatus(item)"
              >
                {{ item.status === 1 ? '隐藏' : '显示' }}
              </button>
              <span
                class="rounded px-2 py-0.5 text-xs"
                :class="
                  item.status === 1
                    ? 'bg-emerald-50 text-emerald-700'
                    : 'bg-slate-100 text-slate-600'
                "
              >
                {{ item.status === 1 ? '显示中' : '已隐藏' }}
              </span>
            </td>
          </tr>
        </tbody>
      </table>
    </div>

    <!-- 分页 -->
    <div v-if="total > filter.size" class="mt-4 flex items-center justify-end gap-2 text-sm">
      <button
        class="rounded border border-slate-300 px-3 py-1 transition hover:bg-slate-100 disabled:opacity-50"
        :disabled="filter.current <= 1"
        @click="filter.current--; load()"
      >
        上一页
      </button>
      <span class="text-slate-500">第 {{ filter.current }} / {{ totalPages }} 页</span>
      <button
        class="rounded border border-slate-300 px-3 py-1 transition hover:bg-slate-100 disabled:opacity-50"
        :disabled="filter.current >= totalPages"
        @click="filter.current++; load()"
      >
        下一页
      </button>
    </div>
  </section>
</template>
