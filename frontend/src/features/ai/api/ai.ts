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
import type { StreamChatHandlers } from '@/features/ai/utils/sse'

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
