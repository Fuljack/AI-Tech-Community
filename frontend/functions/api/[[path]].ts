/**
 * Pages Functions：/api/* → BACKEND_ORIGIN
 *
 * 文件路由说明：functions/api/[[path]].ts 是可选 catch-all，
 * 同时匹配 /api 与 /api/任意/子路径（含 /api/ai/chat 这类 SSE 流式接口）。
 * 所有 HTTP 方法统一交给 onRequest 处理，代理逻辑见 ../_shared/proxy.ts。
 */
import { proxyToBackend, type ProxyContext } from '../_shared/proxy'

export const onRequest = (context: ProxyContext): Promise<Response> => proxyToBackend(context)
