<script setup lang="ts">
/**
 * AI 助手页 AIChatView（Task-D017-3，对应 PROJECT_DESIGN § 六 6.2 页面结构与交互 / 6.6 SSE / 6.9 安全）
 *
 * 页面由四块构成：页头 → 消息列表（aria-live）→ 操作条 → 输入区。
 * 交互要点：
 *  - Enter 发送、Shift + Enter 换行、空白禁用发送、输入区禁用时仍可「停止生成」
 *  - 流式增量逐帧渲染（打字机），输出中自动滚底；用户手动上滑后暂停，回到底部恢复
 *  - 三种状态气泡：思考中（三点）/ 错误（可重试）/ 限流（倒计时）
 *  - 刷新由 sessionStorage 恢复（useChatStore）；「新对话」换 sessionId 并清空
 *
 * 渲染安全（§6.9）：AI 输出是纯文本增量，统一交给 MarkdownViewer（markdown-it html:false），
 * 本页**不做任何 v-html**；引用标题走模板插值（自动转义），链接只允许 http/https 与站内相对路径。
 */
import { computed, defineAsyncComponent, nextTick, onBeforeUnmount, onMounted, ref } from 'vue'
import { RouterLink } from 'vue-router'
import { AiChatError, isAbortError, streamChat, type AiReference } from '@/api/ai'
import { useChatStore, type ChatMessage } from '@/stores/chat'

/**
 * 体积优化（Task-D017-4）：MarkdownViewer 依赖 markdown-it（约 283 KB 独立 chunk），
 * 改为异步组件后 /ai 路由 chunk 不再静态依赖它；mounted 时并行预取，
 * 首个回答开始渲染前基本已就绪，不牺牲流式体验。
 */
const loadMarkdownViewer = () => import('@/components/business/MarkdownViewer.vue')
const MarkdownViewer = defineAsyncComponent({ loader: loadMarkdownViewer, delay: 0 })

/** 单问最长字数（与后端 L4 校验一致：1~200 字） */
const MAX_LENGTH = 200

/** 限流倒计时秒数（L1：1 IP / 5 秒 1 次） */
const RATE_LIMIT_SECONDS = 5

/** 推荐问题（首屏空态展示，点击直接发送） */
const SUGGESTIONS: string[] = [
  '你做过哪些 AI 项目？',
  '你的技术栈是什么？',
  '介绍一下你的工作经历',
  '你写过哪些博客？',
  '你觉得自己最难的项目是哪个？',
  '怎么联系你？',
]

const chat = useChatStore()

const draft = ref('')
const streaming = ref(false)
const controller = ref<AbortController | null>(null)
const scrollEl = ref<HTMLElement | null>(null)
const textareaEl = ref<HTMLTextAreaElement | null>(null)
/** 消息区是否停在底部（用户上滑后为 false，自动滚动暂停） */
const nearBottom = ref(true)
/** 限流剩余秒数（> 0 时禁止发送） */
const cooldown = ref(0)
let cooldownTimer: ReturnType<typeof setInterval> | null = null

const messages = computed(() => chat.messages)
const draftLength = computed(() => countChars(draft.value))
const canSend = computed(
  () => draft.value.trim().length > 0 && draftLength.value <= MAX_LENGTH && !streaming.value && cooldown.value === 0,
)
const showSuggestions = computed(() => messages.value.length === 0)

/** 按码点计数（emoji / 生僻字算 1 个字，和后端 codePointCount 口径一致） */
function countChars(text: string): number {
  return Array.from(text).length
}

/** 按码点截断到上限，避免 maxlength 在代理对处切半 */
function clipToLimit(text: string): string {
  const chars = Array.from(text)
  return chars.length > MAX_LENGTH ? chars.slice(0, MAX_LENGTH).join('') : text
}

// ------------------------------------------------------------------
// 输入区：自适应高度 + 字数计数
// ------------------------------------------------------------------

function autoResize() {
  const el = textareaEl.value
  if (!el) return
  el.style.height = 'auto'
  // 最多 5 行左右，超出后内部滚动
  el.style.height = `${Math.min(el.scrollHeight, 156)}px`
}

function onInput() {
  if (draftLength.value > MAX_LENGTH) draft.value = clipToLimit(draft.value)
  autoResize()
}

/** Enter 发送 / Shift + Enter 换行；输入法组合输入（isComposing）时不拦截 */
function onKeydown(event: KeyboardEvent) {
  if (event.key !== 'Enter') return
  if (event.shiftKey || event.isComposing || event.keyCode === 229) return
  event.preventDefault()
  void send(draft.value)
}

// ------------------------------------------------------------------
// 滚动：自动滚底 + 用户上滑暂停
// ------------------------------------------------------------------

/** 距底部 64px 以内都算「在底部」，避免亚像素抖动导致反复暂停 */
function onScroll() {
  const el = scrollEl.value
  if (!el) return
  nearBottom.value = el.scrollHeight - el.scrollTop - el.clientHeight < 64
}

async function scrollToBottom(force = false) {
  await nextTick()
  const el = scrollEl.value
  if (!el) return
  if (!force && !nearBottom.value) return
  el.scrollTop = el.scrollHeight
  nearBottom.value = true
}

// ------------------------------------------------------------------
// 发送 / 流式消费 / 重试 / 停止 / 新对话
// ------------------------------------------------------------------

async function send(raw: string) {
  const question = raw.trim()
  if (!question || streaming.value || cooldown.value > 0) return
  if (countChars(question) > MAX_LENGTH) return

  draft.value = ''
  await nextTick()
  autoResize()
  nearBottom.value = true

  chat.addMessage({ role: 'user', content: question, status: 'done' })
  const assistant = chat.addMessage({ role: 'assistant', content: '', status: 'pending' })
  await scrollToBottom(true)
  await runStream(assistant.id, question)
}

/** 实际跑一次 SSE：同一个 sessionId 贯穿整场会话（含重试） */
async function runStream(messageId: string, question: string) {
  const ctrl = new AbortController()
  controller.value = ctrl
  streaming.value = true
  chat.patchMessage(messageId, {
    content: '',
    references: undefined,
    error: undefined,
    status: 'streaming',
  })

  try {
    await streamChat({
      question,
      sessionId: chat.sessionId,
      signal: ctrl.signal,
      // 首帧 sessionId 以服务端为准（非法 / 缺失时后端会重新生成）
      onSessionId: (id) => chat.setSessionId(id),
      onDelta: (delta) => {
        chat.appendContent(messageId, delta)
        void scrollToBottom()
      },
      onReferences: (refs) => chat.patchMessage(messageId, { references: refs }),
    })

    const current = chat.messages.find((item) => item.id === messageId)
    if (current && !current.content.trim()) {
      // 流正常结束但一个字都没有：当作错误态，给用户「重试」出口
      chat.patchMessage(messageId, {
        status: 'error',
        error: { code: -1, message: '这次没有收到回答，请重试' },
      })
    } else {
      chat.patchMessage(messageId, { status: 'done' })
    }
  } catch (error) {
    if (isAbortError(error)) {
      // 用户点「停止生成」或离开页面：保留已输出内容并标注「已停止」（§6.2）
      chat.patchMessage(messageId, { status: 'stopped' })
    } else if (error instanceof AiChatError) {
      chat.patchMessage(messageId, {
        status: 'error',
        error: { code: error.code, message: error.message },
      })
      if (error.code === 42902) startCooldown(RATE_LIMIT_SECONDS)
    } else {
      chat.patchMessage(messageId, {
        status: 'error',
        error: { code: -1, message: '网络异常，请稍后重试' },
      })
    }
  } finally {
    streaming.value = false
    controller.value = null
    void scrollToBottom()
  }
}

/** L1 限流倒计时：期间发送按钮禁用，倒计时归零后自动恢复 */
function startCooldown(seconds: number) {
  cooldown.value = seconds
  if (cooldownTimer) clearInterval(cooldownTimer)
  cooldownTimer = setInterval(() => {
    cooldown.value = Math.max(0, cooldown.value - 1)
    if (cooldown.value === 0 && cooldownTimer) {
      clearInterval(cooldownTimer)
      cooldownTimer = null
    }
  }, 1000)
}

function stopGenerating() {
  controller.value?.abort()
}

/** 找到该 AI 消息之前最近的一条用户提问（重试复用，不重复插入用户气泡） */
function questionBefore(index: number): string {
  for (let i = index - 1; i >= 0; i -= 1) {
    const item = chat.messages[i]
    if (item && item.role === 'user') return item.content
  }
  return ''
}

async function retry(message: ChatMessage) {
  if (streaming.value || cooldown.value > 0) return
  const index = chat.messages.findIndex((item) => item.id === message.id)
  if (index < 0) return
  const question = questionBefore(index)
  if (!question) return
  await runStream(message.id, question)
}

async function newConversation() {
  controller.value?.abort()
  chat.reset()
  draft.value = ''
  await nextTick()
  autoResize()
  await scrollToBottom(true)
  textareaEl.value?.focus()
}

// ------------------------------------------------------------------
// 消息状态判定 + 引用卡片链接安全
// ------------------------------------------------------------------

function isThinking(message: ChatMessage): boolean {
  return message.role === 'assistant' && (message.status === 'pending' || (message.status === 'streaming' && !message.content))
}

function isTyping(message: ChatMessage): boolean {
  return message.status === 'streaming' && !!message.content
}

/** 错误文案：限流时带倒计时，其余原样展示后端 message */
function errorText(message: ChatMessage): string {
  const error = message.error
  if (!error) return '回答出错了，请重试'
  if (error.code === 42902 && cooldown.value > 0) return `${error.message}（${cooldown.value}s）`
  return error.message
}

function canRetry(message: ChatMessage): boolean {
  const code = message.error?.code
  // 额度用尽（42903）当天重试无意义
  if (code === 42903) return false
  return !streaming.value && cooldown.value === 0
}

/** 引用标题：只取字符串并交给模板插值（Vue 自动 HTML 转义，绝不拼 HTML 字符串） */
function referenceTitle(ref: AiReference): string {
  const title = typeof ref.title === 'string' ? ref.title.trim() : ''
  return title || '未命名来源'
}

function referenceKind(ref: AiReference): string {
  if (ref.type === 'project') return '项目'
  if (ref.type === 'article') return '文章'
  if (ref.type === 'profile') return '关于'
  return '来源'
}

/** 只放行 http/https 外链与站内相对路径 / #锚点（§6.9 链接白名单） */
function resolveReferenceUrl(ref: AiReference): string | null {
  const raw = typeof ref.url === 'string' ? ref.url.trim() : ''
  if (raw) {
    if (/^https?:\/\//i.test(raw) || raw.startsWith('/') || raw.startsWith('#')) return raw
    return null
  }
  if (ref.type === 'project' && ref.id) return `/projects/${ref.id}`
  if (ref.type === 'article' && (ref.slug || ref.id)) return `/blog/${ref.slug || ref.id}`
  if (ref.type === 'profile') return '/about'
  return null
}

interface RenderedReference {
  key: string
  url: string
  external: boolean
  label: string
  kind: string
}

function renderReferences(message: ChatMessage): RenderedReference[] {
  const list = message.references ?? []
  const result: RenderedReference[] = []
  list.forEach((ref, index) => {
    const url = resolveReferenceUrl(ref)
    if (!url) return
    result.push({
      key: `${message.id}-ref-${index}`,
      url,
      external: /^https?:\/\//i.test(url),
      label: referenceTitle(ref),
      kind: referenceKind(ref),
    })
  })
  return result
}

onMounted(() => {
  // 空闲时段预取 MarkdownViewer chunk：不挤占首屏关键路径，用户开始对话前通常已就绪
  const prefetch = () => void loadMarkdownViewer()
  const idle = (window as Window & {
    requestIdleCallback?: (cb: () => void, opts?: { timeout: number }) => number
  }).requestIdleCallback
  if (typeof idle === 'function') idle(prefetch, { timeout: 2000 })
  else setTimeout(prefetch, 800)
})

onBeforeUnmount(() => {
  if (cooldownTimer) {
    clearInterval(cooldownTimer)
    cooldownTimer = null
  }
  // 离开页面即断开 SSE：后端会同步中断 LLM 读取，不再白烧 token（§6.7）
  controller.value?.abort()
})
</script>

<template>
  <div class="chat-shell flex flex-col overflow-hidden bg-slate-50 text-slate-900 dark:bg-slate-950 dark:text-slate-100">
    <div class="mx-auto flex h-full w-full max-w-[960px] flex-1 flex-col overflow-hidden px-4 sm:px-6">
      <!-- 页头 -->
      <header class="shrink-0 border-b border-slate-200 py-4 dark:border-slate-800 sm:py-5">
        <div class="flex items-start gap-3">
          <span
            aria-hidden
            class="flex h-10 w-10 shrink-0 items-center justify-center rounded-xl bg-gradient-to-br from-emerald-400 to-cyan-500 text-sm font-black text-slate-950"
          >
            AI
          </span>
          <div class="min-w-0 flex-1">
            <h1 class="text-lg font-bold tracking-tight sm:text-xl">问问我的 AI 助手</h1>
            <p class="mt-1 text-xs leading-relaxed text-slate-500 dark:text-slate-400 sm:text-sm">
              基于我的经历、项目与博客作答，只聊我本人；资料里没有的会说「暂时没有提到」。
            </p>
          </div>
          <p
            class="hidden shrink-0 rounded-full border border-amber-200 bg-amber-50 px-3 py-1 text-xs font-medium text-amber-700 dark:border-amber-500/30 dark:bg-amber-500/10 dark:text-amber-300 sm:block"
          >
            AI 生成内容仅供参考
          </p>
        </div>
        <p class="mt-2 text-xs font-medium text-amber-600 dark:text-amber-400 sm:hidden">
          AI 生成内容仅供参考
        </p>
      </header>

      <!-- 消息列表 -->
      <div
        ref="scrollEl"
        class="min-h-0 flex-1 overflow-y-auto overscroll-contain py-5"
        role="log"
        aria-live="polite"
        aria-label="对话消息"
        @scroll.passive="onScroll"
      >
        <!-- 首屏空态：欢迎语 + 推荐问题 -->
        <div v-if="showSuggestions" class="flex h-full flex-col items-center justify-center px-2 text-center">
          <p class="text-base font-semibold text-slate-700 dark:text-slate-200">你好，我是袁正宇的 AI 助手</p>
          <p class="mt-2 max-w-md text-sm leading-relaxed text-slate-500 dark:text-slate-400">
            问我他的项目、技术栈、工作经历或联系方式；也可以从下面的问题开始。
          </p>
          <div class="mt-6 flex flex-wrap justify-center gap-2">
            <button
              v-for="item in SUGGESTIONS"
              :key="item"
              type="button"
              class="rounded-full border border-slate-200 bg-white px-3.5 py-2 text-sm text-slate-600 transition hover:-translate-y-0.5 hover:border-emerald-400 hover:text-emerald-700 focus:outline-none focus-visible:ring-2 focus-visible:ring-emerald-400 focus-visible:ring-offset-2 dark:border-slate-700 dark:bg-slate-800 dark:text-slate-300 dark:hover:border-emerald-500 dark:hover:text-emerald-300 dark:focus-visible:ring-offset-slate-950"
              :aria-label="`发送推荐问题：${item}`"
              @click="send(item)"
            >
              {{ item }}
            </button>
          </div>
        </div>

        <!-- 对话流 -->
        <ol v-else class="space-y-5">
          <li
            v-for="(message, index) in messages"
            :key="message.id"
            class="flex"
            :class="message.role === 'user' ? 'justify-end' : 'justify-start'"
          >
            <!-- 用户气泡（右侧 · emerald） -->
            <div
              v-if="message.role === 'user'"
              class="max-w-[86%] rounded-2xl rounded-br-sm bg-emerald-600 px-4 py-2.5 text-sm leading-relaxed text-white shadow-sm dark:bg-emerald-500 dark:text-slate-950 sm:max-w-[75%]"
            >
              <p class="whitespace-pre-wrap break-words">{{ message.content }}</p>
            </div>

            <!-- AI 气泡（左侧 · slate） -->
            <div v-else class="w-full max-w-[94%] sm:max-w-[86%]">
              <div
                class="rounded-2xl rounded-bl-sm border border-slate-200 bg-white px-4 py-3 shadow-sm dark:border-slate-700 dark:bg-slate-800"
              >
                <!-- 思考中：三点动画 -->
                <div v-if="isThinking(message)" class="flex items-center gap-1.5 py-1">
                  <span class="h-1.5 w-1.5 animate-bounce rounded-full bg-slate-400 [animation-delay:-0.3s] dark:bg-slate-500" />
                  <span class="h-1.5 w-1.5 animate-bounce rounded-full bg-slate-400 [animation-delay:-0.15s] dark:bg-slate-500" />
                  <span class="h-1.5 w-1.5 animate-bounce rounded-full bg-slate-400 dark:bg-slate-500" />
                  <span class="ml-1 text-xs text-slate-400 dark:text-slate-500">思考中…</span>
                </div>

                <!-- 正文：Markdown 渲染（html:false） -->
                <div v-if="message.content" class="chat-md text-sm text-slate-700 dark:text-slate-200">
                  <MarkdownViewer :source="message.content" />
                </div>

                <!-- 打字机光标 -->
                <span
                  v-if="isTyping(message)"
                  aria-hidden
                  class="ml-0.5 inline-block h-3.5 w-[3px] animate-pulse rounded-full bg-emerald-500 align-middle dark:bg-emerald-400"
                />

                <!-- 引用来源 -->
                <div
                  v-if="renderReferences(message).length"
                  class="mt-3 border-t border-slate-100 pt-2.5 dark:border-slate-700"
                >
                  <p class="mb-2 text-xs font-medium text-slate-400 dark:text-slate-500">参考来源</p>
                  <div class="flex flex-wrap gap-2">
                    <template v-for="ref in renderReferences(message)" :key="ref.key">
                      <a
                        v-if="ref.external"
                        :href="ref.url"
                        target="_blank"
                        rel="noopener noreferrer"
                        class="inline-flex max-w-full items-center gap-1.5 rounded-lg border border-slate-200 bg-slate-50 px-2.5 py-1.5 text-xs text-slate-600 transition hover:border-emerald-400 hover:text-emerald-700 dark:border-slate-600 dark:bg-slate-700/60 dark:text-slate-300 dark:hover:border-emerald-500 dark:hover:text-emerald-300"
                      >
                        <span class="rounded bg-white px-1.5 py-0.5 font-semibold text-emerald-700 dark:bg-slate-800 dark:text-emerald-300">
                          {{ ref.kind }}
                        </span>
                        <span class="truncate">{{ ref.label }}</span>
                      </a>
                      <RouterLink
                        v-else
                        :to="ref.url"
                        class="inline-flex max-w-full items-center gap-1.5 rounded-lg border border-slate-200 bg-slate-50 px-2.5 py-1.5 text-xs text-slate-600 transition hover:border-emerald-400 hover:text-emerald-700 focus:outline-none focus-visible:ring-2 focus-visible:ring-emerald-400 dark:border-slate-600 dark:bg-slate-700/60 dark:text-slate-300 dark:hover:border-emerald-500 dark:hover:text-emerald-300"
                      >
                        <span class="rounded bg-white px-1.5 py-0.5 font-semibold text-emerald-700 dark:bg-slate-800 dark:text-emerald-300">
                          {{ ref.kind }}
                        </span>
                        <span class="truncate">{{ ref.label }}</span>
                      </RouterLink>
                    </template>
                  </div>
                </div>

                <!-- 已停止 -->
                <p v-if="message.status === 'stopped'" class="mt-2 text-xs text-slate-400 dark:text-slate-500">
                  已停止生成
                </p>

                <!-- 错误 / 限流 -->
                <div
                  v-if="message.status === 'error'"
                  class="mt-2 rounded-lg border border-rose-200 bg-rose-50 px-3 py-2 text-xs text-rose-700 dark:border-rose-500/30 dark:bg-rose-500/10 dark:text-rose-300"
                >
                  <p class="break-words">{{ errorText(message) }}</p>
                  <button
                    v-if="canRetry(message)"
                    type="button"
                    class="mt-1.5 inline-flex items-center gap-1 rounded-md border border-rose-300 px-2 py-1 font-medium transition hover:bg-rose-100 focus:outline-none focus-visible:ring-2 focus-visible:ring-rose-400 dark:border-rose-500/40 dark:hover:bg-rose-500/20"
                    :aria-label="`重新发送第 ${Math.floor(index / 2) + 1} 个问题`"
                    @click="retry(message)"
                  >
                    重试
                  </button>
                </div>
              </div>
            </div>
          </li>
        </ol>

        <!-- 回到底部（用户上滑后出现） -->
        <div v-if="!nearBottom" class="sticky bottom-2 flex justify-center">
          <button
            type="button"
            class="rounded-full border border-slate-200 bg-white/95 px-3 py-1 text-xs text-slate-600 shadow-sm backdrop-blur transition hover:text-emerald-700 dark:border-slate-700 dark:bg-slate-800/95 dark:text-slate-300 dark:hover:text-emerald-300"
            aria-label="回到底部查看最新回复"
            @click="scrollToBottom(true)"
          >
            回到底部 ↓
          </button>
        </div>
      </div>

      <!-- 操作条 + 输入区 -->
      <div class="shrink-0 border-t border-slate-200 pt-3 pb-4 dark:border-slate-800">
        <div class="mb-2 flex items-center justify-between gap-3">
          <button
            type="button"
            class="rounded-md px-2 py-1 text-xs font-medium text-slate-500 transition hover:bg-slate-100 hover:text-slate-800 focus:outline-none focus-visible:ring-2 focus-visible:ring-emerald-400 dark:text-slate-400 dark:hover:bg-slate-800 dark:hover:text-slate-100"
            aria-label="开始新对话（清空当前消息并更换会话 ID）"
            @click="newConversation"
          >
            新对话
          </button>

          <button
            v-if="streaming"
            type="button"
            class="rounded-md border border-slate-300 px-2.5 py-1 text-xs font-medium text-slate-600 transition hover:border-rose-400 hover:text-rose-600 focus:outline-none focus-visible:ring-2 focus-visible:ring-rose-400 dark:border-slate-600 dark:text-slate-300 dark:hover:border-rose-500 dark:hover:text-rose-300"
            aria-label="停止生成"
            @click="stopGenerating"
          >
            停止生成
          </button>
          <span v-else class="text-xs text-slate-400 dark:text-slate-500">Enter 发送 · Shift + Enter 换行</span>
        </div>

        <form
          class="rounded-2xl border border-slate-300 bg-white px-3 py-2 transition focus-within:border-emerald-500 focus-within:ring-1 focus-within:ring-emerald-500 dark:border-slate-700 dark:bg-slate-800 dark:focus-within:border-emerald-500"
          @submit.prevent="send(draft)"
        >
          <label class="sr-only" for="ai-chat-input">向 AI 助手提问</label>
          <textarea
            id="ai-chat-input"
            ref="textareaEl"
            v-model="draft"
            rows="1"
            :maxlength="MAX_LENGTH"
            :disabled="streaming"
            placeholder="问问我的项目、经历或技术栈…（Enter 发送）"
            class="w-full resize-none border-0 bg-transparent py-1 text-sm leading-relaxed text-slate-900 placeholder:text-slate-400 focus:outline-none disabled:cursor-not-allowed disabled:opacity-60 dark:text-slate-100 dark:placeholder:text-slate-500"
            aria-describedby="ai-chat-counter"
            @input="onInput"
            @keydown="onKeydown"
          />

          <div class="mt-1.5 flex items-center justify-between gap-3">
            <span
              id="ai-chat-counter"
              class="text-xs tabular-nums"
              :class="draftLength > MAX_LENGTH ? 'text-rose-600 dark:text-rose-400' : 'text-slate-400 dark:text-slate-500'"
            >
              {{ draftLength }}/{{ MAX_LENGTH }}
            </span>
            <button
              type="submit"
              :disabled="!canSend"
              aria-label="发送问题"
              class="inline-flex items-center gap-1.5 rounded-lg bg-emerald-600 px-4 py-1.5 text-sm font-semibold text-white transition hover:bg-emerald-700 focus:outline-none focus-visible:ring-2 focus-visible:ring-emerald-400 focus-visible:ring-offset-2 disabled:cursor-not-allowed disabled:bg-slate-300 disabled:text-slate-500 dark:disabled:bg-slate-700 dark:disabled:text-slate-400 dark:focus-visible:ring-offset-slate-950"
            >
              发送
            </button>
          </div>
        </form>
      </div>
    </div>
  </div>
</template>

<style scoped>
/* 移动端地址栏高度抖动：优先 dvh，不支持时退回 vh（4rem = 站点导航 h-16） */
.chat-shell {
  height: calc(100vh - 4rem);
}

@supports (height: 100dvh) {
  .chat-shell {
    height: calc(100dvh - 4rem);
  }
}

/* MarkdownViewer 默认是「文章正文」字号（16px / 70ch / 大段间距），聊天气泡里要压缩一档 */
.chat-md :deep(.markdown-body) {
  max-width: none;
  font-size: 0.9375rem;
  line-height: 1.7;
}

.chat-md :deep(.markdown-body p) {
  margin: 0.35em 0;
}

.chat-md :deep(.markdown-body p:first-child) {
  margin-top: 0;
}

.chat-md :deep(.markdown-body p:last-child) {
  margin-bottom: 0;
}

.chat-md :deep(.markdown-body ul),
.chat-md :deep(.markdown-body ol) {
  margin: 0.4em 0;
}

.chat-md :deep(.markdown-body h1),
.chat-md :deep(.markdown-body h2),
.chat-md :deep(.markdown-body h3) {
  margin: 0.6em 0 0.4em;
  font-size: 1rem;
  padding-top: 0;
  border-top: 0;
}
</style>
