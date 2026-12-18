<script setup lang="ts">
/**
 * 小小袁 · AI 助手对话面板（AiChatPanel）
 *
 * 由悬浮球 AiFab 唤起：桌面为右下角浮层（360 × min(72vh, 600px)），移动端全屏。
 * 业务逻辑自原 AIChatView.vue 迁移（Task-D017-3，对应 PROJECT_DESIGN § 六 6.2 / 6.6 / 6.9），改造点：
 *  - 整页容器 → 浮层；页头压缩为 48px 单行（身份 + 新对话 + 关闭）
 *  - 圆角收敛到规范上限 12px（原页面 rounded-2xl = 16px 属越规）
 *  - 关闭面板即断开 SSE（省 token）；消息由 useChatStore 持久化，重开不丢
 *
 * 渲染安全（§6.9）：AI 输出统一交给 MarkdownViewer（markdown-it html:false），本组件不做任何 v-html；
 * 引用标题走模板插值（自动转义），链接只允许 http/https 与站内相对路径。
 */
import { computed, defineAsyncComponent, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { RouterLink } from 'vue-router'
import {
  AiChatError,
  isAbortError,
  streamChatRaw,
  type AiReference,
  type StreamRawMessage,
} from '@/features/ai/api/ai'
import { useChatStore, type ChatMessage } from '@/features/ai/stores/chat'

/**
 * 体积优化（Task-D017-4）：MarkdownViewer 依赖 markdown-it（约 283 KB 独立 chunk），
 * 保持异步组件，面板首次渲染时按需拉取；AiFab 会在空闲时预取，打开面板基本已就绪。
 */
const loadMarkdownViewer = () => import('@/shared/components/MarkdownViewer.vue')
const MarkdownViewer = defineAsyncComponent({ loader: loadMarkdownViewer, delay: 0 })

/** 单问最长字数（与后端 L4 校验一致：1~200 字） */
const MAX_LENGTH = 200

/** 限流倒计时秒数（L1：1 IP / 5 秒 1 次） */
const RATE_LIMIT_SECONDS = 5

/** 推荐问题（空态展示，点击直接发送；面板窄，只留 4 条） */
const SUGGESTIONS: string[] = [
  '你做过哪些 AI 项目？',
  '你的技术栈是什么？',
  '介绍一下你的工作经历',
  '怎么联系你？',
]

const emit = defineEmits<{
  (e: 'close'): void
  (e: 'streaming', value: boolean): void
}>()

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
  // 面板内最多约 4 行，超出后内部滚动
  el.style.height = `${Math.min(el.scrollHeight, 104)}px`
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

  const history = historyBefore(chat.messages.length)
  chat.addMessage({ role: 'user', content: question, status: 'done' })
  const assistant = chat.addMessage({ role: 'assistant', content: '', status: 'pending' })
  await scrollToBottom(true)
  await runStream(assistant.id, question, history)
}

/**
 * 实际跑一次 SSE：同一个 sessionId 贯穿整场会话（含重试）。
 *
 * 走通用流式接口 /api/ai/stream：该通道把模型输出原样逐帧推回，
 * 不套「小小袁」人设、不做 RAG 话术改写，多轮上下文由 history 显式携带。
 */
async function runStream(messageId: string, question: string, history: StreamRawMessage[] = []) {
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
    await streamChatRaw({
      messages: [...history, { role: 'user', content: question }],
      sessionId: chat.sessionId || undefined,
      // 站点面板保留「小小袁」人设与资料引用；外部页面接入时不传此开关，走纯直通
      useProfileContext: true,
      signal: ctrl.signal,
      // 首帧 sessionId 以服务端为准（非法 / 缺失时后端会重新生成）
      onSessionId: (id) => chat.setSessionId(id),
      onDelta: (delta) => {
        chat.appendContent(messageId, delta)
        void scrollToBottom()
      },
      onReferences: (refs) => chat.patchMessage(messageId, { references: refs }),
      // 流内异常帧：模型侧失败时把原因落到错误态，不留空白等用户猜
      onError: (message, code) => {
        chat.patchMessage(messageId, { error: { code, message } })
      },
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
      // 用户点「停止生成」或关闭面板：保留已输出内容并标注「已停止」（§6.2）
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

/** 取该位置之前的对话作为多轮上下文：只取已完成且有正文的消息，最多 6 条（3 轮） */
function historyBefore(index: number): StreamRawMessage[] {
  const picked: StreamRawMessage[] = []
  for (let i = index - 1; i >= 0 && picked.length < 6; i -= 1) {
    const item = chat.messages[i]
    if (!item) continue
    if (item.status !== 'done') continue
    if (item.role !== 'user' && item.role !== 'assistant') continue
    if (!item.content.trim()) continue
    picked.unshift({ role: item.role, content: item.content })
  }
  return picked
}

async function retry(message: ChatMessage) {
  if (streaming.value || cooldown.value > 0) return
  const index = chat.messages.findIndex((item) => item.id === message.id)
  if (index < 0) return
  const question = questionBefore(index)
  if (!question) return
  await runStream(message.id, question, historyBefore(index))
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
  if (ref.type === 'profile') return '/#about'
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

// ------------------------------------------------------------------
// 生命周期：焦点 / Esc 关闭 / 卸载断开 SSE
// ------------------------------------------------------------------

/** 生成状态上抛给悬浮球，用于加快呼吸节奏 */
watch(streaming, (value) => emit('streaming', value))

function close() {
  emit('close')
}

function onWindowKeydown(event: KeyboardEvent) {
  if (event.key === 'Escape') {
    event.stopPropagation()
    close()
  }
}

onMounted(() => {
  window.addEventListener('keydown', onWindowKeydown)
  textareaEl.value?.focus()
  void scrollToBottom(true)
})

onBeforeUnmount(() => {
  window.removeEventListener('keydown', onWindowKeydown)
  if (cooldownTimer) {
    clearInterval(cooldownTimer)
    cooldownTimer = null
  }
  // 关闭面板即断开 SSE：后端会同步中断 LLM 读取，不再白烧 token（§6.7）
  controller.value?.abort()
})
</script>

<template>
  <div
    id="xy-ai-panel"
    class="xy-panel flex flex-col overflow-hidden border border-slate-200 bg-white text-slate-900 dark:border-slate-700 dark:bg-slate-900 dark:text-slate-100"
    role="dialog"
    aria-modal="false"
    aria-label="小小袁 AI 助手"
  >
    <!-- 头部：身份 + 新对话 + 关闭 -->
    <header class="flex h-12 shrink-0 items-center gap-2 border-b border-slate-200 px-3 dark:border-slate-800">
      <span
        aria-hidden="true"
        class="flex h-6 w-6 shrink-0 items-center justify-center rounded-md border border-emerald-500/30 text-emerald-600 dark:text-emerald-400"
      >
        <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.75" stroke-linecap="round" stroke-linejoin="round">
          <path d="M21 11.5a8.38 8.38 0 0 1-.9 3.8 8.5 8.5 0 0 1-7.6 4.7 8.38 8.38 0 0 1-3.8-.9L3 21l1.9-5.7a8.38 8.38 0 0 1-.9-3.8 8.5 8.5 0 0 1 4.7-7.6 8.38 8.38 0 0 1 3.8-.9h.5a8.48 8.48 0 0 1 8 8v.5z" />
          <path d="M12 8.6l1.1 2.3 2.3 1.1-2.3 1.1L12 15.4l-1.1-2.3L8.6 12l2.3-1.1z" />
        </svg>
      </span>
      <div class="min-w-0 flex-1 leading-tight">
        <p class="truncate text-sm font-semibold">小小袁</p>
        <p class="truncate text-[11px] text-slate-500 dark:text-slate-400">袁正宇的 AI 分身</p>
      </div>

      <button
        type="button"
        class="flex h-7 w-7 items-center justify-center rounded-md text-slate-500 transition hover:bg-slate-100 hover:text-slate-800 focus:outline-none focus-visible:ring-2 focus-visible:ring-emerald-400 dark:text-slate-400 dark:hover:bg-slate-800 dark:hover:text-slate-100"
        aria-label="开始新对话（清空当前消息并更换会话 ID）"
        @click="newConversation"
      >
        <svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.75" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
          <path d="M3 12a9 9 0 1 0 2.6-6.4" />
          <path d="M3 4v5h5" />
        </svg>
      </button>

      <button
        type="button"
        class="flex h-7 w-7 items-center justify-center rounded-md text-slate-500 transition hover:bg-slate-100 hover:text-slate-800 focus:outline-none focus-visible:ring-2 focus-visible:ring-emerald-400 dark:text-slate-400 dark:hover:bg-slate-800 dark:hover:text-slate-100"
        aria-label="关闭小小袁对话面板"
        @click="close"
      >
        <svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.75" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
          <path d="M18 6 6 18M6 6l12 12" />
        </svg>
      </button>
    </header>

    <!-- 消息区 -->
    <div
      ref="scrollEl"
      class="min-h-0 flex-1 overflow-y-auto overscroll-contain px-3 py-4"
      role="log"
      aria-live="polite"
      aria-label="对话消息"
      @scroll.passive="onScroll"
    >
      <!-- 空态：欢迎语 + 推荐问题 -->
      <div v-if="showSuggestions" class="flex h-full flex-col justify-center">
        <p class="text-sm font-semibold text-slate-700 dark:text-slate-200">你好，我是小小袁</p>
        <p class="mt-1.5 text-[13px] leading-relaxed text-slate-500 dark:text-slate-400">
          袁正宇的 AI 分身，只聊他本人的经历、项目与博客；资料里没有的会说「暂时没有提到」。
        </p>
        <div class="mt-4 flex flex-wrap gap-1.5">
          <button
            v-for="item in SUGGESTIONS"
            :key="item"
            type="button"
            class="rounded-md border border-slate-200 bg-white px-2.5 py-1.5 text-left text-xs text-slate-600 transition hover:border-emerald-400 hover:text-emerald-700 focus:outline-none focus-visible:ring-2 focus-visible:ring-emerald-400 dark:border-slate-700 dark:bg-slate-800 dark:text-slate-300 dark:hover:border-emerald-500 dark:hover:text-emerald-300"
            :aria-label="`发送推荐问题：${item}`"
            @click="send(item)"
          >
            {{ item }}
          </button>
        </div>
        <p class="mt-4 text-[11px] text-slate-400 dark:text-slate-500">AI 生成内容仅供参考</p>
      </div>

      <!-- 对话流 -->
      <ol v-else class="space-y-4">
        <li
          v-for="(message, index) in messages"
          :key="message.id"
          class="flex"
          :class="message.role === 'user' ? 'justify-end' : 'justify-start'"
        >
          <!-- 用户气泡（右侧 · emerald） -->
          <div
            v-if="message.role === 'user'"
            class="max-w-[85%] rounded-xl rounded-br-sm bg-emerald-600 px-3 py-2 text-[13px] leading-relaxed text-white dark:bg-emerald-500 dark:text-slate-950"
          >
            <p class="whitespace-pre-wrap break-words">{{ message.content }}</p>
          </div>

          <!-- AI 气泡（左侧 · slate） -->
          <div v-else class="w-full">
            <div class="rounded-xl rounded-bl-sm border border-slate-200 bg-slate-50 px-3 py-2.5 dark:border-slate-700 dark:bg-slate-800">
              <!-- 思考中：三点 -->
              <div v-if="isThinking(message)" class="flex items-center gap-1.5 py-0.5">
                <span class="h-1.5 w-1.5 animate-bounce rounded-full bg-slate-400 [animation-delay:-0.3s] dark:bg-slate-500" />
                <span class="h-1.5 w-1.5 animate-bounce rounded-full bg-slate-400 [animation-delay:-0.15s] dark:bg-slate-500" />
                <span class="h-1.5 w-1.5 animate-bounce rounded-full bg-slate-400 dark:bg-slate-500" />
                <span class="ml-1 text-[11px] text-slate-400 dark:text-slate-500">思考中…</span>
              </div>

              <!-- 正文：Markdown 渲染（html:false） -->
              <div v-if="message.content" class="chat-md text-[13px] text-slate-700 dark:text-slate-200">
                <MarkdownViewer :source="message.content" />
              </div>

              <!-- 打字机光标 -->
              <span
                v-if="isTyping(message)"
                aria-hidden="true"
                class="ml-0.5 inline-block h-3.5 w-[3px] animate-pulse rounded-full bg-emerald-500 align-middle dark:bg-emerald-400"
              />

              <!-- 引用来源 -->
              <div v-if="renderReferences(message).length" class="mt-2.5 border-t border-slate-200 pt-2 dark:border-slate-700">
                <p class="mb-1.5 text-[11px] font-medium text-slate-400 dark:text-slate-500">参考来源</p>
                <div class="flex flex-wrap gap-1.5">
                  <template v-for="ref in renderReferences(message)" :key="ref.key">
                    <a
                      v-if="ref.external"
                      :href="ref.url"
                      target="_blank"
                      rel="noopener noreferrer"
                      class="inline-flex max-w-full items-center gap-1 rounded-md border border-slate-200 bg-white px-2 py-1 text-[11px] text-slate-600 transition hover:border-emerald-400 hover:text-emerald-700 dark:border-slate-600 dark:bg-slate-700/60 dark:text-slate-300 dark:hover:border-emerald-500 dark:hover:text-emerald-300"
                    >
                      <span class="font-semibold text-emerald-700 dark:text-emerald-300">{{ ref.kind }}</span>
                      <span class="truncate">{{ ref.label }}</span>
                    </a>
                    <RouterLink
                      v-else
                      :to="ref.url"
                      class="inline-flex max-w-full items-center gap-1 rounded-md border border-slate-200 bg-white px-2 py-1 text-[11px] text-slate-600 transition hover:border-emerald-400 hover:text-emerald-700 focus:outline-none focus-visible:ring-2 focus-visible:ring-emerald-400 dark:border-slate-600 dark:bg-slate-700/60 dark:text-slate-300 dark:hover:border-emerald-500 dark:hover:text-emerald-300"
                    >
                      <span class="font-semibold text-emerald-700 dark:text-emerald-300">{{ ref.kind }}</span>
                      <span class="truncate">{{ ref.label }}</span>
                    </RouterLink>
                  </template>
                </div>
              </div>

              <!-- 已停止 -->
              <p v-if="message.status === 'stopped'" class="mt-1.5 text-[11px] text-slate-400 dark:text-slate-500">
                已停止生成
              </p>

              <!-- 错误 / 限流 -->
              <div
                v-if="message.status === 'error'"
                class="mt-1.5 rounded-md border border-rose-200 bg-rose-50 px-2 py-1.5 text-[11px] text-rose-700 dark:border-rose-500/30 dark:bg-rose-500/10 dark:text-rose-300"
              >
                <p class="break-words">{{ errorText(message) }}</p>
                <button
                  v-if="canRetry(message)"
                  type="button"
                  class="mt-1 inline-flex items-center rounded border border-rose-300 px-1.5 py-0.5 font-medium transition hover:bg-rose-100 focus:outline-none focus-visible:ring-2 focus-visible:ring-rose-400 dark:border-rose-500/40 dark:hover:bg-rose-500/20"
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
      <div v-if="!nearBottom" class="sticky bottom-1 flex justify-center">
        <button
          type="button"
          class="rounded-full border border-slate-200 bg-white/95 px-2.5 py-1 text-[11px] text-slate-600 transition hover:text-emerald-700 dark:border-slate-700 dark:bg-slate-800/95 dark:text-slate-300 dark:hover:text-emerald-300"
          aria-label="回到底部查看最新回复"
          @click="scrollToBottom(true)"
        >
          回到底部 ↓
        </button>
      </div>
    </div>

    <!-- 输入区 -->
    <div class="shrink-0 border-t border-slate-200 px-3 py-2.5 dark:border-slate-800">
      <form
        class="rounded-lg border border-slate-300 bg-white px-2.5 py-1.5 transition focus-within:border-emerald-500 focus-within:ring-1 focus-within:ring-emerald-500 dark:border-slate-700 dark:bg-slate-800"
        @submit.prevent="send(draft)"
      >
        <label class="sr-only" for="xy-ai-input">向小小袁提问</label>
        <textarea
          id="xy-ai-input"
          ref="textareaEl"
          v-model="draft"
          rows="1"
          :maxlength="MAX_LENGTH"
          :disabled="streaming"
          placeholder="问问他的项目、经历或技术栈…"
          class="w-full resize-none border-0 bg-transparent py-1 text-[13px] leading-relaxed text-slate-900 placeholder:text-slate-400 focus:outline-none disabled:cursor-not-allowed disabled:opacity-60 dark:text-slate-100 dark:placeholder:text-slate-500"
          aria-describedby="xy-ai-counter"
          @input="onInput"
          @keydown="onKeydown"
        />

        <div class="mt-1 flex items-center justify-between gap-2">
          <span
            id="xy-ai-counter"
            class="text-[11px] tabular-nums"
            :class="draftLength > MAX_LENGTH ? 'text-rose-600 dark:text-rose-400' : 'text-slate-400 dark:text-slate-500'"
          >
            {{ draftLength }}/{{ MAX_LENGTH }}
          </span>

          <div class="flex items-center gap-1.5">
            <button
              v-if="streaming"
              type="button"
              class="rounded-md border border-slate-300 px-2 py-0.5 text-[11px] font-medium text-slate-600 transition hover:border-rose-400 hover:text-rose-600 focus:outline-none focus-visible:ring-2 focus-visible:ring-rose-400 dark:border-slate-600 dark:text-slate-300 dark:hover:border-rose-500 dark:hover:text-rose-300"
              aria-label="停止生成"
              @click="stopGenerating"
            >
              停止
            </button>
            <button
              type="submit"
              :disabled="!canSend"
              aria-label="发送问题"
              class="inline-flex items-center rounded-md bg-emerald-600 px-3 py-1 text-xs font-semibold text-white transition hover:bg-emerald-700 focus:outline-none focus-visible:ring-2 focus-visible:ring-emerald-400 focus-visible:ring-offset-2 disabled:cursor-not-allowed disabled:bg-slate-300 disabled:text-slate-500 dark:disabled:bg-slate-700 dark:disabled:text-slate-400 dark:focus-visible:ring-offset-slate-900"
            >
              发送
            </button>
          </div>
        </div>
      </form>

      <p class="mt-1.5 hidden text-[11px] text-slate-400 sm:block dark:text-slate-500">Enter 发送 · Shift + Enter 换行</p>
    </div>
  </div>
</template>

<style scoped>
/* 桌面：右下角浮层，锚在悬浮球上方 12px（球 52 + 间距 12 + 边距 24） */
.xy-panel {
  position: fixed;
  right: 1.5rem;
  bottom: 5.5rem;
  z-index: 50;
  width: 360px;
  height: min(72vh, 600px);
  border-radius: 12px;
  box-shadow: 0 4px 12px rgba(15, 23, 42, 0.08);
  animation: xy-panel-in 200ms cubic-bezier(0.4, 0, 0.2, 1);
}

@keyframes xy-panel-in {
  from {
    opacity: 0;
    transform: translateY(8px);
  }
  to {
    opacity: 1;
    transform: none;
  }
}

/* 移动端：全屏，避免浮层挤压阅读区 */
@media (max-width: 639.98px) {
  .xy-panel {
    top: 0;
    right: 0;
    bottom: 0;
    left: 0;
    width: 100%;
    height: 100vh;
    border: 0;
    border-radius: 0;
  }

  @supports (height: 100dvh) {
    .xy-panel {
      height: 100dvh;
    }
  }
}

/* MarkdownViewer 默认是「文章正文」口径，气泡内压缩一档 */
.chat-md :deep(.markdown-body) {
  max-width: none;
  font-size: 0.8125rem;
  line-height: 1.65;
}

.chat-md :deep(.markdown-body p) {
  margin: 0.3em 0;
}

.chat-md :deep(.markdown-body p:first-child) {
  margin-top: 0;
}

.chat-md :deep(.markdown-body p:last-child) {
  margin-bottom: 0;
}

.chat-md :deep(.markdown-body ul),
.chat-md :deep(.markdown-body ol) {
  margin: 0.35em 0;
  padding-left: 1.1em;
}

.chat-md :deep(.markdown-body h1),
.chat-md :deep(.markdown-body h2),
.chat-md :deep(.markdown-body h3) {
  margin: 0.5em 0 0.35em;
  font-size: 0.875rem;
  padding-top: 0;
  border-top: 0;
}

/* 降低动效偏好：去掉浮层入场位移 */
@media (prefers-reduced-motion: reduce) {
  .xy-panel {
    animation: none;
  }
}
</style>
