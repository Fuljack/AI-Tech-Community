/**
 * AI 助手会话 Store（Task-D017-3，对应 PROJECT_DESIGN § 六 6.5 / 6.2「刷新页面」）
 *
 * 访客没有账号，会话靠「客户端持有 + 服务端只读」：
 *  - sessionId 由 crypto.randomUUID() 生成，存 sessionStorage（刷新保留、关标签页即清空）
 *  - 消息列表同样存 sessionStorage，刷新后仍在；「新对话」换新 ID 并清空
 *  - 服务端可能重新生成 sessionId（非法 / 缺失），以首帧回传值覆盖本地
 *
 * 注意：这里只存「展示所需的最小结构」，不缓存任何服务端上下文（§6.5 隐私：上下文永不回传前端）。
 */
import { defineStore } from 'pinia'
import { computed, ref } from 'vue'
import type { AiReference } from '@/features/ai/api/ai'

export type ChatRole = 'user' | 'assistant'

/**
 * 消息状态机：
 * pending（已发出、还没收到任何增量）→ streaming（收增量中）→ done
 * 另外两条终态：stopped（用户停止 / 离开页面）、error（失败，可重试）
 */
export type ChatMessageStatus = 'pending' | 'streaming' | 'done' | 'stopped' | 'error'

export interface ChatMessageError {
  /** 业务码：400 / 42902 / 42903 / 0 网络 / -1 其他 */
  code: number
  message: string
}

export interface ChatMessage {
  id: string
  role: ChatRole
  /** 纯文本（AI 侧是 Markdown 源文，渲染交给 MarkdownViewer） */
  content: string
  status: ChatMessageStatus
  /** 引用来源（references 帧，可多次累加） */
  references?: AiReference[]
  error?: ChatMessageError
  createdAt: number
}

/** sessionStorage 键：会话状态（sessionId + 消息） */
const STORAGE_KEY = 'ai_chat_state_v1'

/** sessionId 合法形态（与后端 SESSION_ID_PATTERN 对齐，避免发出必被重生成的 ID） */
const SESSION_ID_PATTERN = /^[0-9a-fA-F-]{16,64}$/

interface PersistedState {
  sessionId?: string
  messages?: ChatMessage[]
}

/** 生成 UUID（非安全上下文下 crypto.randomUUID 不可用，做一次降级） */
function createId(): string {
  if (typeof crypto !== 'undefined' && typeof crypto.randomUUID === 'function') {
    try {
      return crypto.randomUUID()
    } catch {
      // 降级到下面手写实现
    }
  }
  const bytes = new Uint8Array(16)
  if (typeof crypto !== 'undefined' && typeof crypto.getRandomValues === 'function') {
    crypto.getRandomValues(bytes)
  } else {
    for (let i = 0; i < bytes.length; i += 1) {
      bytes[i] = Math.floor(Math.random() * 256)
    }
  }
  // 按 UUID v4 规范打版本位与变体位
  bytes[6] = (bytes[6] & 0x0f) | 0x40
  bytes[8] = (bytes[8] & 0x3f) | 0x80
  const hex = Array.from(bytes, (b) => b.toString(16).padStart(2, '0')).join('')
  return `${hex.slice(0, 8)}-${hex.slice(8, 12)}-${hex.slice(12, 16)}-${hex.slice(16, 20)}-${hex.slice(20)}`
}

function isValidSessionId(value: unknown): value is string {
  return typeof value === 'string' && SESSION_ID_PATTERN.test(value.trim())
}

/** 从 sessionStorage 恢复状态（损坏 / 早期结构一律当作空态，绝不因脏数据白屏） */
function readPersisted(): PersistedState {
  if (typeof sessionStorage === 'undefined') return {}
  try {
    const raw = sessionStorage.getItem(STORAGE_KEY)
    if (!raw) return {}
    const parsed: unknown = JSON.parse(raw)
    if (!parsed || typeof parsed !== 'object') return {}
    return parsed as PersistedState
  } catch {
    return {}
  }
}

/** 逐条校验恢复出来的消息，丢弃结构不符的条目 */
function sanitizeMessages(input: unknown): ChatMessage[] {
  if (!Array.isArray(input)) return []
  const messages: ChatMessage[] = []
  for (const item of input) {
    if (!item || typeof item !== 'object') continue
    const raw = item as Partial<ChatMessage>
    if (typeof raw.content !== 'string') continue
    if (raw.role !== 'user' && raw.role !== 'assistant') continue
    const status: ChatMessageStatus =
      raw.status === 'pending' || raw.status === 'streaming' ? 'stopped' : (raw.status ?? 'done')
    messages.push({
      id: typeof raw.id === 'string' && raw.id ? raw.id : createId(),
      role: raw.role,
      content: raw.content,
      // 刷新后不可能还在流式：把 pending / streaming 归一为 stopped，避免出现永远转圈的气泡
      status,
      references: Array.isArray(raw.references) ? (raw.references as AiReference[]) : undefined,
      error: raw.error && typeof raw.error === 'object' ? raw.error : undefined,
      createdAt: typeof raw.createdAt === 'number' ? raw.createdAt : Date.now(),
    })
  }
  return messages
}

export const useChatStore = defineStore('chat', () => {
  const persisted = readPersisted()

  /** 当前会话 ID（sessionStorage 持久化） */
  const sessionId = ref<string>(isValidSessionId(persisted.sessionId) ? persisted.sessionId.trim() : createId())

  /** 当前会话消息列表 */
  const messages = ref<ChatMessage[]>(sanitizeMessages(persisted.messages))

  const hasMessages = computed(() => messages.value.length > 0)

  // 落盘节流：流式期间每来一帧都写 sessionStorage 会造成明显卡顿，统一 150ms 合并
  let flushTimer: ReturnType<typeof setTimeout> | null = null

  function writeNow() {
    if (flushTimer) {
      clearTimeout(flushTimer)
      flushTimer = null
    }
    if (typeof sessionStorage === 'undefined') return
    try {
      sessionStorage.setItem(
        STORAGE_KEY,
        JSON.stringify({ sessionId: sessionId.value, messages: messages.value }),
      )
    } catch {
      // 隐私模式 / 配额满：放弃持久化，功能仍可用
    }
  }

  function persist(delay = 150) {
    if (delay <= 0) {
      writeNow()
      return
    }
    if (flushTimer) clearTimeout(flushTimer)
    flushTimer = setTimeout(() => {
      flushTimer = null
      writeNow()
    }, delay)
  }

  // 关标签页 / 切后台时补一次同步落盘，避免最后半句丢失
  if (typeof window !== 'undefined') {
    window.addEventListener('pagehide', writeNow)
  }

  /** 覆盖 sessionId（服务端首帧回传时以服务端为准） */
  function setSessionId(next: string) {
    if (!isValidSessionId(next)) return
    const value = next.trim()
    if (value === sessionId.value) return
    sessionId.value = value
    persist(0)
  }

  /** 追加一条消息，返回其引用（后续 increment 直接改这个对象） */
  function addMessage(message: Omit<ChatMessage, 'id' | 'createdAt'> & { id?: string }): ChatMessage {
    const entity: ChatMessage = {
      id: message.id ?? createId(),
      role: message.role,
      content: message.content,
      status: message.status,
      references: message.references,
      error: message.error,
      createdAt: Date.now(),
    }
    messages.value.push(entity)
    persist(0)
    return entity
  }

  /** 按 id 打补丁（内容 / 状态 / 引用），找不到则静默忽略 */
  function patchMessage(id: string, patch: Partial<Omit<ChatMessage, 'id'>>) {
    const target = messages.value.find((item) => item.id === id)
    if (!target) return
    Object.assign(target, patch)
    persist()
  }

  /** 追加流式增量（最高频调用，走节流落盘） */
  function appendContent(id: string, delta: string) {
    if (!delta) return
    const target = messages.value.find((item) => item.id === id)
    if (!target) return
    target.content += delta
    if (target.status === 'pending') target.status = 'streaming'
    persist()
  }

  /** 新对话：换新 sessionId + 清空消息（§6.2 操作条） */
  function reset() {
    messages.value = []
    sessionId.value = createId()
    persist(0)
  }

  return {
    sessionId,
    messages,
    hasMessages,
    setSessionId,
    addMessage,
    patchMessage,
    appendContent,
    reset,
    persist: writeNow,
  }
})
