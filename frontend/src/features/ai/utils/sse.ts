/**
 * SSE 帧解析（从 api/ai.ts 抽出的纯逻辑，便于单测）
 *
 * 为什么单独抽出来：
 *  - 解析逻辑全是「字符串进、回调出」，与 fetch / 网络无关，抽成纯函数后可直接用
 *    字符串构造用例，不必伪造 Response；
 *  - api/ai.ts 只保留「发请求 + 按 Content-Type 分流 + 把字节流交给这里」三件事。
 *
 * 协议（PROJECT_DESIGN §6.6）：
 *  1. 帧以空行分隔（兼容 \r\n\r\n）；
 *  2. 只认 `data:` 字段（event / id / retry 本协议未使用）；
 *  3. 以 `:` 开头的注释帧是心跳（`: ping`），整行忽略；
 *  4. `data: [DONE]` 表示结束，返回 true 让调用方主动断开；
 *  5. 单帧 JSON 解析失败一律忽略（半帧 / 心跳不能把整条流打挂）。
 *
 * 安全：本模块只把纯文本增量交给上层，不碰 v-html；渲染由 MarkdownViewer 负责。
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

/** 流式回调：全部可选，调用方按需监听 */
export interface StreamChatHandlers {
  /** 首帧回传的 sessionId（服务端可能重新生成，前端应覆盖本地） */
  onSessionId?: (sessionId: string) => void
  /** 内容增量（纯文本，可能为空帧） */
  onDelta?: (text: string) => void
  /** 引用来源（可多次累加） */
  onReferences?: (references: AiReference[]) => void
  /**
   * 异常帧（`data: {"error":"...","code":x}`）
   * 只在「流已建立之后模型侧出错」时出现，用于区分「模型没答」与「链路断了」
   */
  onError?: (message: string, code: number) => void
  /** 收到 [DONE] */
  onDone?: () => void
}

/** 从缓冲区取出一帧（以空行分隔），返回帧内容与剩余缓冲 */
export function takeFrame(buffer: string): { frame: string; rest: string } | null {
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
export function handleFrame(frame: string, handlers: StreamChatHandlers): boolean {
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
    error?: unknown
    code?: unknown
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
  if (typeof node.error === 'string' && node.error) {
    const code = typeof node.code === 'number' ? node.code : -1
    handlers.onError?.(node.error, code)
  }
  return false
}

/**
 * 消费一段已解码的缓冲：把其中所有完整帧依次交给 handlers。
 *
 * @returns rest = 尚未成帧的残留（可能是半帧，也可能是中文被 chunk 切断的前半段）
 *          done = 是否遇到 [DONE]（调用方应立即停止读取）
 */
export function parseSseChunk(
  buffer: string,
  handlers: StreamChatHandlers,
): { rest: string; done: boolean } {
  let rest = buffer
  let frame = takeFrame(rest)
  while (frame) {
    rest = frame.rest
    if (handleFrame(frame.frame, handlers)) {
      return { rest, done: true }
    }
    frame = takeFrame(rest)
  }
  return { rest, done: false }
}

/**
 * 消费 SSE 字节流：
 *  - TextDecoder 增量解码（多字节中文可能被 chunk 切断，必须 stream: true + 残留 buffer）
 *  - 按空行切帧（兼容 \r\n\r\n）
 *  - 剥 `data:` 前缀；`:` 开头的注释帧（心跳 ping）整行忽略
 *  - 遇 [DONE] 立即结束并释放 reader
 */
export async function consumeStream(
  body: ReadableStream<Uint8Array>,
  handlers: StreamChatHandlers,
): Promise<void> {
  const reader = body.getReader()
  const decoder = new TextDecoder('utf-8')
  let buffer = ''

  try {
    while (true) {
      const { done, value } = await reader.read()
      if (done) break
      buffer += decoder.decode(value, { stream: true })

      const parsed = parseSseChunk(buffer, handlers)
      buffer = parsed.rest
      if (parsed.done) {
        // 收到 [DONE]：主动断开，避免连接挂着等后端超时
        await reader.cancel().catch(() => undefined)
        return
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
