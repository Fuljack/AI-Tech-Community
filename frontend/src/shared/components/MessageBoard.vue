<script setup lang="ts">
/**
 * 留言板 MessageBoard（Task-C010 / M9 / F08）
 *  - 列表：只展示 status=1 的留言
 *  - 表单：昵称 / 内容必填，邮箱可选
 *  - 提交：同一 IP 60 秒 1 条（后端 Redis 滑动窗口限流，超限返回 429）
 *  - 提交成功后「乐观更新」把新留言插到列表顶部
 *
 * 用法：<MessageBoard target-type="home" /> 或 <MessageBoard target-type="article" :target-id="3" />
 */
import { computed, onMounted, reactive, ref } from 'vue'
import { createMessage, fetchMessages, type MessageItem } from '@/shared/api/message'

const props = withDefaults(
  defineProps<{
    /** 留言对象类型 */
    targetType: 'home' | 'article'
    /** 留言对象 ID（targetType=article 时必填） */
    targetId?: number
  }>(),
  { targetId: undefined },
)

const list = ref<MessageItem[]>([])
const total = ref(0)
const loading = ref(false)
const submitting = ref(false)
const errorMsg = ref('')
const successMsg = ref('')

const form = reactive({
  nickname: '',
  email: '',
  content: '',
})

const canSubmit = computed(
  () => form.nickname.trim().length > 0 && form.content.trim().length > 0 && !submitting.value,
)

const formatDate = (d?: string) => (d ? d.slice(0, 16) : '')

async function load() {
  loading.value = true
  errorMsg.value = ''
  try {
    const res = await fetchMessages({
      targetType: props.targetType,
      targetId: props.targetId,
      current: 1,
      size: 50,
    })
    list.value = res.data?.records ?? []
    total.value = res.data?.total ?? 0
  } catch (e) {
    errorMsg.value = (e as { message?: string })?.message ?? '留言加载失败'
  } finally {
    loading.value = false
  }
}

async function onSubmit() {
  if (!canSubmit.value) return
  submitting.value = true
  errorMsg.value = ''
  successMsg.value = ''
  try {
    const res = await createMessage({
      nickname: form.nickname.trim(),
      email: form.email.trim() || undefined,
      content: form.content.trim(),
      targetType: props.targetType,
      targetId: props.targetId,
    })
    // 乐观更新：用服务端返回的留言（含权威 createTime），避免客户端拼时间导致时区偏差
    const created = res.data
    if (created?.id) {
      list.value.unshift(created)
      total.value += 1
    } else {
      // 兜底：服务端没返回实体时重新拉一次列表
      await load()
    }
    form.content = ''
    successMsg.value = '留言已提交，感谢你的关注！'
  } catch (e) {
    errorMsg.value = (e as { message?: string })?.message ?? '提交失败'
  } finally {
    submitting.value = false
  }
}

onMounted(load)
</script>

<template>
  <div class="rounded-xl border border-slate-200 bg-white p-6 sm:p-8 dark:border-slate-800 dark:bg-slate-800">
    <!-- 标题 -->
    <div class="mb-6 flex items-baseline gap-3">
      <h3 class="text-xl font-semibold text-slate-900 dark:text-slate-100">留言板</h3>
      <span class="text-sm text-slate-400 dark:text-slate-500">共 {{ total }} 条</span>
    </div>

    <!-- 表单 -->
    <form class="mb-8 space-y-3" @submit.prevent="onSubmit">
      <div class="grid grid-cols-1 gap-3 sm:grid-cols-2">
        <div>
          <label class="mb-1 block text-xs font-medium text-slate-500 dark:text-slate-400" for="msg-nickname">
            昵称 <span class="text-rose-500">*</span>
          </label>
          <input
            id="msg-nickname"
            v-model="form.nickname"
            type="text"
            maxlength="30"
            placeholder="怎么称呼你？"
            class="w-full rounded-md border border-slate-300 bg-white px-3 py-2 text-sm text-slate-900 focus:border-emerald-500 focus:outline-none focus:ring-1 focus:ring-emerald-500 dark:border-slate-600 dark:bg-slate-900 dark:text-slate-100 dark:focus:border-emerald-500"
          />
        </div>
        <div>
          <label class="mb-1 block text-xs font-medium text-slate-500 dark:text-slate-400" for="msg-email">
            邮箱（可选，不会公开）
          </label>
          <input
            id="msg-email"
            v-model="form.email"
            type="email"
            maxlength="100"
            placeholder="方便回复你，不会公开显示"
            class="w-full rounded-md border border-slate-300 bg-white px-3 py-2 text-sm text-slate-900 focus:border-emerald-500 focus:outline-none focus:ring-1 focus:ring-emerald-500 dark:border-slate-600 dark:bg-slate-900 dark:text-slate-100 dark:focus:border-emerald-500"
          />
        </div>
      </div>

      <div>
        <label class="mb-1 block text-xs font-medium text-slate-500 dark:text-slate-400" for="msg-content">
          留言内容 <span class="text-rose-500">*</span>
        </label>
        <textarea
          id="msg-content"
          v-model="form.content"
          rows="4"
          maxlength="500"
          placeholder="说点什么吧…"
          class="w-full resize-y rounded-md border border-slate-300 bg-white px-3 py-2 text-sm text-slate-900 focus:border-emerald-500 focus:outline-none focus:ring-1 focus:ring-emerald-500 dark:border-slate-600 dark:bg-slate-900 dark:text-slate-100 dark:focus:border-emerald-500"
        />
        <p class="mt-1 text-right text-xs text-slate-400 dark:text-slate-500">{{ form.content.length }} / 500</p>
      </div>

      <div class="flex flex-wrap items-center gap-3">
        <button
          type="submit"
          :disabled="!canSubmit"
          class="rounded-md bg-emerald-500 px-5 py-2 text-sm font-semibold text-white transition hover:bg-emerald-600 disabled:cursor-not-allowed disabled:opacity-50"
        >
          {{ submitting ? '提交中…' : '提交留言' }}
        </button>
        <span class="text-xs text-slate-400 dark:text-slate-500">同一 IP 每分钟可提交 1 条</span>
      </div>

      <p v-if="errorMsg" class="rounded-md border border-rose-200 bg-rose-50 px-3 py-2 text-sm text-rose-700 dark:border-rose-500/40 dark:bg-rose-500/10 dark:text-rose-300">
        {{ errorMsg }}
      </p>
      <p v-if="successMsg" class="rounded-md border border-emerald-200 bg-emerald-50 px-3 py-2 text-sm text-emerald-700 dark:border-emerald-500/40 dark:bg-emerald-500/10 dark:text-emerald-300">
        {{ successMsg }}
      </p>
    </form>

    <!-- 列表 -->
    <div v-if="loading" class="py-10 text-center text-sm text-slate-400 dark:text-slate-500">加载中…</div>
    <p v-else-if="!list.length" class="py-10 text-center text-sm text-slate-400 dark:text-slate-500">
      还没有留言，来抢沙发吧。
    </p>
    <ul v-else class="divide-y divide-slate-100 dark:divide-slate-700">
      <li v-for="m in list" :key="m.id" class="py-4 first:pt-0 last:pb-0">
        <div class="mb-1 flex items-center gap-3 text-xs">
          <span class="font-semibold text-slate-900 dark:text-slate-100">{{ m.nickname }}</span>
          <span class="text-slate-400 dark:text-slate-500">{{ formatDate(m.createTime) }}</span>
        </div>
        <p class="whitespace-pre-wrap text-sm leading-relaxed text-slate-700 dark:text-slate-300">
          {{ m.content }}
        </p>
      </li>
    </ul>
  </div>
</template>
