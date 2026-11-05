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

/** 引用来源类型（后端 RagReferenceVO.type） */
export type ReferenceType = 'profile' | 'project' | 'article'

/** 引用来源（对应 references 帧的元素） */
export interface AiReference {
  /** profile / project / article */
  type?: ReferenceType | string
  /** 记录主键 */
  id?: number | null
  /** 标题（渲染时必须转义，禁止当 HTML 用） */
  title?: string | null
  /** 文章 URL 别名（仅 article 有值） */
  slug?: string | null
  /** 后端拼好的站内相对链接（可能为空） */
  url?: string | null
  /** 关键词命中分（仅排查用） */
  score?: number
}

/** SSE 结束标记（字面量，不是 JSON） */
export const DONE_MARKER = '[DONE]'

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

/** 流式回调：全部可选，调用方按需监听 */
export interface StreamChatHandlers {
  /** 首帧回传的 sessionId（服务端可能重新生成，前端应覆盖本地） */
  onSessionId?: (sessionId: string) => void
  /** 内容增量（纯文本，可能为空帧） */
  onDelta?: (text: string) => void
  /** 引用来源（可多次累加） */
  onReferences?: (references: AiReference[]) => void
  /** 收到 [DONE] */
  onDone?: () => void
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

/**
 * 消费 SSE 字节流：
 *  - TextDecoder 增量解码（多字节中文可能被 chunk 切断，必须 stream: true + 残留 buffer）
 *  - 按空行切帧（兼容 \r\n\r\n）
 *  - 剥 `data:` 前缀；`:` 开头的注释帧（心跳 ping）整行忽略
 *  - 遇 [DONE] 立即结束并释放 reader
 */
async function consumeStream(body: ReadableStream<Uint8Array>, handlers: StreamChatHandlers): Promise<void> {
  const reader = body.getReader()
  const decoder = new TextDecoder('utf-8')
  let buffer = ''

  try {
    while (true) {
      const { done, value } = await reader.read()
      if (done) break
      buffer += decoder.decode(value, { stream: true })

      let frame = takeFrame(buffer)
      while (frame) {
        buffer = frame.rest
        const finished = handleFrame(frame.frame, handlers)
        if (finished) {
          // 收到 [DONE]：主动断开，避免连接挂着等后端超时
          await reader.cancel().catch(() => undefined)
          return
        }
        frame = takeFrame(buffer)
      }
    }
    // 收尾：把解码器残留 + 最后一个没被空行结尾的帧也处理掉（后端正常都以空行结尾，属兜底）
    buffer += decoder.decode()
    const tail = buffer.trim()
    if (tail) handleFrame(tail, handlers)
  } finally {
    try {
      reader.releaseLock()
    } catch {
      // reader 可能已 cancel / 已释放，忽略
    }
  }
}

/** 从缓冲区取出一帧（以空行分隔），返回帧内容与剩余缓冲 */
function takeFrame(buffer: string): { frame: string; rest: string } | null {
  const match = /\r?\n\r?\n/.exec(buffer)
  if (!match || match.index === undefined) return null
  return {
    frame: buffer.slice(0, match.index),
    rest: buffer.slice(match.index + match[0].length),
  }
}

/**
 * 处理单帧：返回 true 表示收到 [DONE]（调用方应结束读取）。
 * 解析失败的帧一律忽略——心跳 / 半帧都不能让整条流报错。
 */
function handleFrame(frame: string, handlers: StreamChatHandlers): boolean {
  const dataLines: string[] = []
  for (const rawLine of frame.split(/\r?\n/)) {
    // 注释帧（`: ping`）与空行直接跳过
    if (!rawLine || rawLine.startsWith(':')) continue
    // 只认 data 字段：event / id / retry 本协议未使用
    if (!rawLine.startsWith('data:')) continue
    let value = rawLine.slice(5)
    if (value.startsWith(' ')) value = value.slice(1)
    dataLines.push(value)
  }
  if (dataLines.length === 0) return false

  const payload = dataLines.join('\n').trim()
  if (!payload) return false
  if (payload === DONE_MARKER) {
    handlers.onDone?.()
    return true
  }

  let parsed: unknown
  try {
    parsed = JSON.parse(payload)
  } catch {
    return false
  }
  if (!parsed || typeof parsed !== 'object') return false

  const node = parsed as {
    sessionId?: unknown
    content?: unknown
    references?: unknown
  }

  if (typeof node.sessionId === 'string' && node.sessionId) {
    handlers.onSessionId?.(node.sessionId)
  }
  if (typeof node.content === 'string' && node.content) {
    handlers.onDelta?.(node.content)
  }
  if (Array.isArray(node.references) && node.references.length > 0) {
    handlers.onReferences?.(node.references as AiReference[])
  }
  return false
}
