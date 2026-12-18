/**
 * Cloudflare Pages Functions 反向代理共享实现
 *
 * 目标：让前端在 Pages 上保持「同源」调用（VITE_API_BASE_URL=/api 不变），
 *      由 Pages Functions 把 /api/* 与 /uploads/* 转发到 BACKEND_ORIGIN 指定的后端源站，
 *      从而不需要给后端改 CORS 配置。
 *
 * 关键点：
 *  1. 请求头透传：剔除逐跳头与 Cloudflare 自身头，补 X-Forwarded-For / X-Real-IP，
 *     保留 Authorization / Cookie / Content-Type 等业务头，后端据此仍能鉴权、记录真实 IP；
 *  2. 超时：普通请求 30s 超时 → 504；SSE 请求不设总超时（后端 SseEmitter 自身 60s 收尾），
 *     只把客户端的 abort 透传给上游 fetch，做到「浏览器断开即停止上游拉取」；
 *  3. SSE 不缓冲：直接把上游 ReadableStream 交给 Response，不读取、不改写 body，
 *     并显式补 cache-control: no-cache, no-transform 与 x-accel-buffering: no；
 *  4. 上游响应里的 content-encoding / content-length 必须删除：Workers 的 fetch 会自动解压
 *     body，若沿用上游的头会让浏览器拿到「声明了 gzip 实际已解压」的响应而解析失败。
 *
 * 该文件位于 functions/_shared/ 下，以 _ 开头的目录不参与路由，仅被下方函数引用。
 */

export interface Env {
  /** 后端源站，例如 https://api.example.com（可带路径前缀，如 https://example.com/backend） */
  BACKEND_ORIGIN?: string
}

/** Pages Functions 上下文的最小类型声明，避免为此引入 @cloudflare/workers-types 依赖 */
export interface ProxyContext {
  request: Request
  env: Env
  params: Record<string, string | string[]>
  next: () => Promise<Response>
  waitUntil: (promise: Promise<unknown>) => void
}

/** 逐跳头：只对单跳连接有意义，不能跨代理转发 */
const HOP_BY_HOP_HEADERS = [
  'connection',
  'keep-alive',
  'proxy-authenticate',
  'proxy-authorization',
  'te',
  'trailer',
  'transfer-encoding',
  'upgrade',
]

/** Cloudflare 注入的头：删掉后由本代理按真实链路重建，避免后端拿到伪造值 */
const CLOUDFLARE_HEADERS = [
  'cf-connecting-ip',
  'cf-ipcountry',
  'cf-visitor',
  'cf-worker',
  'cf-ray',
  'cdn-loop',
]

/** 普通（非流式）请求等待上游响应头的超时时间 */
const UPSTREAM_TIMEOUT_MS = 30_000

/** 拼接「后端前缀路径 + 原始请求路径」，避免出现 // 或丢掉前缀 */
function joinUrlPath(basePath: string, requestPath: string): string {
  const base = basePath.replace(/\/+$/, '')
  const suffix = requestPath.startsWith('/') ? requestPath : `/${requestPath}`
  const joined = `${base}${suffix}`
  return joined === '' ? '/' : joined
}

/** 解析 BACKEND_ORIGIN，非法或未配置时返回 null */
function resolveBackendOrigin(raw: string | undefined): URL | null {
  const value = (raw ?? '').trim()
  if (!value) return null
  try {
    const url = new URL(value)
    if (url.protocol !== 'http:' && url.protocol !== 'https:') return null
    return url
  } catch {
    return null
  }
}

/** 组装转发给上游的请求头 */
function buildUpstreamHeaders(request: Request, incoming: URL): Headers {
  const headers = new Headers(request.headers)

  for (const name of HOP_BY_HOP_HEADERS) headers.delete(name)
  for (const name of CLOUDFLARE_HEADERS) headers.delete(name)
  // host / content-length 由运行时按目标地址与实际 body 重算，手写会与真实请求不一致
  headers.delete('host')
  headers.delete('content-length')

  const clientIp = request.headers.get('cf-connecting-ip')
  const existingForwardedFor = request.headers.get('x-forwarded-for')
  const forwardedFor = [existingForwardedFor, clientIp].filter((v) => !!v && v !== 'null').join(', ')
  if (forwardedFor) {
    headers.set('x-forwarded-for', forwardedFor)
  } else {
    headers.delete('x-forwarded-for')
  }
  if (clientIp) {
    headers.set('x-real-ip', clientIp)
  }

  headers.set('x-forwarded-proto', incoming.protocol.replace(':', ''))
  headers.set('x-forwarded-host', incoming.host)

  return headers
}

interface TimeoutHandle {
  signal: AbortSignal
  /** 只清掉超时定时器，保留客户端 abort 的透传（响应体还在流式传输时用） */
  clearTimer: () => void
  /** 彻底解绑（请求已结束或失败时用） */
  dispose: () => void
}

function createTimeoutSignal(parent: AbortSignal, timeoutMs: number | null): TimeoutHandle {
  const controller = new AbortController()
  const forwardAbort = () => controller.abort(parent.reason)
  if (parent.aborted) {
    forwardAbort()
  } else {
    parent.addEventListener('abort', forwardAbort, { once: true })
  }

  let timer: ReturnType<typeof setTimeout> | undefined
  const clearTimer = () => {
    if (timer !== undefined) {
      clearTimeout(timer)
      timer = undefined
    }
  }
  if (timeoutMs !== null) {
    timer = setTimeout(() => {
      controller.abort(new DOMException('Upstream timeout', 'TimeoutError'))
    }, timeoutMs)
  }

  return {
    signal: controller.signal,
    clearTimer,
    dispose: () => {
      clearTimer()
      parent.removeEventListener('abort', forwardAbort)
    },
  }
}

/** 组装回给浏览器的响应头 */
function buildDownstreamHeaders(upstream: Response, backend: URL, streaming: boolean): Headers {
  const headers = new Headers(upstream.headers)

  // Workers 会自动解压上游 body，必须同时去掉编码/长度声明，否则浏览器按声明解码失败
  headers.delete('content-encoding')
  headers.delete('content-length')
  headers.delete('transfer-encoding')
  headers.delete('connection')
  headers.delete('keep-alive')

  if (streaming) {
    headers.set('cache-control', 'no-cache, no-transform')
    headers.set('x-accel-buffering', 'no')
  }

  // 后端若返回绝对地址的 302（如 /login），改写成同源相对路径，避免把浏览器带去后端域名
  const location = headers.get('location')
  if (location && location.startsWith(backend.origin)) {
    headers.set('location', location.slice(backend.origin.length) || '/')
  }

  return headers
}

function jsonError(status: number, code: number, message: string): Response {
  return new Response(JSON.stringify({ code, message, data: null }), {
    status,
    headers: {
      'content-type': 'application/json; charset=utf-8',
      'cache-control': 'no-store',
    },
  })
}

function isTimeoutError(error: unknown): boolean {
  return error instanceof Error && error.name === 'TimeoutError'
}

function isAbortError(error: unknown): boolean {
  return error instanceof Error && error.name === 'AbortError'
}

/** 反向代理入口：/api/* 与 /uploads/* 共用 */
export async function proxyToBackend(context: ProxyContext): Promise<Response> {
  const { request } = context
  const incoming = new URL(request.url)
  const backend = resolveBackendOrigin(context.env?.BACKEND_ORIGIN)

  if (!backend) {
    console.error('[pages-proxy] BACKEND_ORIGIN 未配置或不是合法的 http(s) 地址，无法转发', incoming.pathname)
    return jsonError(
      500,
      50001,
      'Pages 环境变量 BACKEND_ORIGIN 未配置，接口代理不可用。请在 Cloudflare Pages 项目设置中添加该变量（值形如 https://api.example.com）。',
    )
  }

  const target = new URL(backend.origin)
  target.pathname = joinUrlPath(backend.pathname, incoming.pathname)
  target.search = incoming.search

  const hasRequestBody = request.method !== 'GET' && request.method !== 'HEAD'
  const acceptsEventStream = (request.headers.get('accept') ?? '').includes('text/event-stream')
  // SSE 不能设总超时（否则长回答会被提前掐断），只透传客户端断开信号
  const isEventStreamCandidate = request.method !== 'HEAD' && acceptsEventStream
  const timeout = createTimeoutSignal(request.signal, isEventStreamCandidate ? null : UPSTREAM_TIMEOUT_MS)

  let upstream: Response
  try {
    upstream = await fetch(target.toString(), {
      method: request.method,
      headers: buildUpstreamHeaders(request, incoming),
      body: hasRequestBody ? request.body : undefined,
      redirect: 'manual',
      signal: timeout.signal,
      cf: { cacheEverything: false },
    })
  } catch (error) {
    timeout.dispose()
    if (isTimeoutError(error)) {
      console.error('[pages-proxy] 上游超时', target.toString())
      return jsonError(504, 50401, `后端响应超时（>${UPSTREAM_TIMEOUT_MS}ms），请稍后重试。`)
    }
    if (isAbortError(error)) {
      // 客户端已断开，返回体不会被消费，这里只是让 Worker 尽快结束
      return jsonError(499, 49901, '客户端已取消请求。')
    }
    console.error('[pages-proxy] 上游不可达', target.toString(), error)
    return jsonError(502, 50201, '无法连接后端服务，请检查 BACKEND_ORIGIN 配置与后端运行状态。')
  }

  const upstreamContentType = upstream.headers.get('content-type') ?? ''
  const streaming = isEventStreamCandidate || upstreamContentType.includes('text/event-stream')

  if (!streaming) {
    // 响应头已到手，清掉定时器，避免大文件（图片等）传输被误中断
    timeout.clearTimer()
  }

  const body = upstream.status === 204 || upstream.status === 304 ? null : upstream.body

  return new Response(body, {
    status: upstream.status,
    statusText: upstream.statusText,
    headers: buildDownstreamHeaders(upstream, backend, streaming),
  })
}
