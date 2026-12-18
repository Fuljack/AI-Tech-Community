/**
 * AI 助手 SSE 客户端（Task-D017-3，对应 PROJECT_DESIGN § 六 6.6 / 6.9）
 *
 * 为什么不用 axios：
 *  - SSE 需要「边读边渲染」，axios 的 XHR adapter 拿到的是整段 body，做不到真流式；
 *  - fetch + response.body.getReader() 能拿到增量 chunk，配合 TextDecoder 增量解码；
 *  - AbortController 天然支撑「停止生成」，中断后立刻断开连接（后端据此中断 LLM 读取，不白烧 token）。
 *
 * 协议（§6.6）：
 *  1. 成功：`Content-Type: text/event-stream`，帧序 sessionId → content 增量 → references → [DONE]
 *  2. 前置校验失败：HTTP 200 + `Content-Type: application/json` 业务码（400 / 42902 / 42903）
 *     —— 所以必须先按 Content-Type 分流，不能一上来就当流处理。
 *  3. 心跳注释帧 `: ping` 每 15s 一次，解析时必须以 `:` 开头的行整行忽略。
 *
 * 安全（§6.9）：本模块只做「把纯文本增量交给上层」，不碰 v-html；
 * 任何内容渲染都交给 MarkdownViewer（markdown-it html:false）。
 */

/**
 * 帧解析（切帧 / 剥 data 前缀 / 心跳忽略 / [DONE]）已抽到 utils/sse.ts，
 * 那边是纯函数实现，可直接用字符串写单测。本文件只负责发请求与按 Content-Type 分流。
 */
import { consumeStream } from '@/features/ai/utils/sse'
import type { AiReference, StreamChatHandlers } from '@/features/ai/utils/sse'

// 既有调用方仍是 `import type { AiReference } from '@/features/ai/api/ai'`，这里保留 re-export
export type { AiReference, ReferenceType, StreamChatHandlers } from '@/features/ai/utils/sse'

const RAW_BASE = import.meta.env.VITE_API_BASE_URL || '/api'

/** `POST /api/ai/chat` 的完整地址（去掉可能存在的尾斜杠） */
const CHAT_ENDPOINT = `${RAW_BASE.replace(/\/$/, '')}/ai/chat`

/**
 * 业务错误（对应后端 Result{code,message,data} 或网关层非 200）。
 * code 约定：400 参数 / 42902 提问太快 / 42903 额度用尽 / 0 网络异常 / -1 其他。
 */
export class AiChatError extends Error {
  /** 业务码（0 = 网络异常，-1 = 未知） */
  readonly code: number

  constructor(code: number, message: string) {
    super(message)
    this.name = 'AiChatError'
    this.code = code
  }

  /** 是否值得让用户点「重试」：额度用尽（42903）当天重试也无效 */
  get retryable(): boolean {
    return this.code !== 42903
  }
}

export interface StreamChatOptions extends StreamChatHandlers {
  question: string
  sessionId?: string
  signal?: AbortSignal
}

/** 判断是否为「用户主动中断」（停止生成 / 离开页面） */
export function isAbortError(error: unknown): boolean {
  if (!error) return false
  const name = (error as { name?: string }).name
  return name === 'AbortError'
}

/**
 * 发起一次 AI 问答，按 SSE 消费增量。
 *
 * @throws {AiChatError} 业务错误（限流 / 参数 / 网络）
 * @throws DOMException  用户中断（name === 'AbortError'，用 isAbortError 判断）
 */
export async function streamChat(options: StreamChatOptions): Promise<void> {
  const { question, sessionId, signal, onSessionId, onDelta, onReferences, onDone } = options

  let response: Response
  try {
    response = await fetch(CHAT_ENDPOINT, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        Accept: 'text/event-stream',
      },
      body: JSON.stringify({ question, sessionId }),
      signal,
    })
  } catch (error) {
    if (isAbortError(error)) throw error
    throw new AiChatError(0, '网络连接失败，请检查网络后重试')
  }

  // 非 200（如网关 502 / 反代超时）——后端契约里业务错误恒为 200，走到这里说明是链路问题
  if (!response.ok) {
    throw new AiChatError(response.status, `服务暂时不可用（HTTP ${response.status}）`)
  }

  const contentType = (response.headers.get('Content-Type') || '').toLowerCase()

  // ① 前置校验失败：HTTP 200 + application/json 业务码（§6.6「失败不进流」）
  if (contentType.includes('application/json')) {
    const payload = await readJsonSafely(response)
    const code = typeof payload?.code === 'number' ? payload.code : -1
    const message =
      typeof payload?.message === 'string' && payload.message
        ? payload.message
        : '请求失败，请稍后重试'
    throw new AiChatError(code, message)
  }

  // ② 成功：进入流式解析
  if (!response.body) {
    throw new AiChatError(-1, '当前浏览器不支持流式响应')
  }

  await consumeStream(response.body, { onSessionId, onDelta, onReferences, onDone })
}

/** 读取 JSON 响应体，解析失败时返回 null（不让解析异常盖住真实错误码） */
async function readJsonSafely(response: Response): Promise<{ code?: number; message?: string } | null> {
  try {
    const text = await response.text()
    if (!text) return null
    const parsed: unknown = JSON.parse(text)
    return parsed && typeof parsed === 'object' ? (parsed as { code?: number; message?: string }) : null
  } catch {
    return null
  }
}


// ------------------------------------------------------------------
// 通用流式接口（POST /api/ai/stream）
// 定位：把模型输出逐帧直推给用户界面。与访客向的 /ai/chat 并存，
//      本通道不套固定人设、不做 RAG 检索与话术改写，多轮上下文由调用方维护。
// ------------------------------------------------------------------

/** 通用流式接口地址（同样走 VITE_API_BASE_URL，默认 /api） */
export const STREAM_ENDPOINT = `${RAW_BASE.replace(/\/$/, '')}/ai/stream`

/** 直通接口的一条消息 */
export interface StreamRawMessage {
  role: 'system' | 'user' | 'assistant'
  content: string
}

/** 通用流式调用参数 */
export interface StreamRawOptions {
  /** 完整对话，按时间顺序；服务端无状态，多轮上下文靠这里带全 */
  messages: StreamRawMessage[]
  /** 会话 ID（服务端会回传，作为当前会话标识，便于日志串联） */
  sessionId?: string
  /**
   * 是否让服务端注入站点资料（「小小袁」人设 + RAG 检索结果）
   * 站点内的 AI 面板传 true 以保留原有人设体验；外部页面接入时留空走纯直通
   */
  useProfileContext?: boolean
  /** 取消信号（停止生成 / 关闭面板） */
  signal?: AbortSignal
  /** 首帧 sessionId */
  onSessionId?: (sessionId: string) => void
  /** 内容增量（纯文本） */
  onDelta?: (text: string) => void
  /** 引用来源（仅 useProfileContext=true 时服务端会下发） */
  onReferences?: (references: AiReference[]) => void
  /** 流内异常帧（此时流已建立，属于模型侧失败） */
  onError?: (message: string, code: number) => void
  /** 收到 [DONE] */
  onDone?: () => void
}

/** 判断是否为主动取消（用户点停止 / 关面板） */
function isAbortLike(error: unknown): boolean {
  return (
    (typeof DOMException !== 'undefined' && error instanceof DOMException && error.name === 'AbortError') ||
    (error instanceof Error && error.name === 'AbortError')
  )
}

/**
 * 调用通用流式接口，把模型输出增量交给 `onDelta`。
 *
 * @throws AiChatError 前置校验失败（HTTP 200 + JSON 业务码）、网络异常，
 *                     以及「流内报错且一个字都没产出」三种情况
 */
export async function streamChatRaw(options: StreamRawOptions): Promise<void> {
  const {
    messages,
    sessionId,
    useProfileContext,
    signal,
    onSessionId,
    onDelta,
    onReferences,
    onError,
    onDone,
  } = options

  let response: Response
  try {
    response = await fetch(STREAM_ENDPOINT, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        Accept: 'text/event-stream',
      },
      body: JSON.stringify({ messages, sessionId, useProfileContext }),
      signal,
    })
  } catch (error) {
    if (isAbortLike(error)) throw error
    throw new AiChatError(0, '网络连接失败，请检查网络后重试')
  }

  if (!response.ok) {
    throw new AiChatError(response.status, `服务暂时不可用（HTTP ${response.status}）`)
  }

  // 失败不进流：后端前置校验失败恒为 application/json 业务码
  const contentType = response.headers.get('Content-Type') || ''
  if (contentType.includes('application/json')) {
    const payload = (await response.json().catch(() => null)) as { code?: number; message?: string } | null
    throw new AiChatError(payload?.code ?? -1, payload?.message || '请求未受理，请稍后重试')
  }

  if (!response.body) {
    throw new AiChatError(-1, '当前浏览器不支持流式响应，请升级后重试')
  }

  // 用对象承载回调里的状态：局部变量在闭包中赋值时 TS 无法收窄，会退化成 never
  const state: {
    received: boolean
    error: { message: string; code: number } | null
  } = { received: false, error: null }

  await consumeStream(response.body, {
    onSessionId,
    onDelta: (text) => {
      state.received = true
      onDelta?.(text)
    },
    onReferences,
    onError: (message, code) => {
      state.error = { message, code }
      onError?.(message, code)
    },
    onDone,
  })

  // 一个字都没产出就报错：交给上层走错误态（有内容时保留已输出内容）
  if (state.error && !state.received) {
    throw new AiChatError(state.error.code, state.error.message)
  }
}
