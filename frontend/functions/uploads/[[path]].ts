/**
 * Pages Functions：/uploads/* → BACKEND_ORIGIN
 *
 * 前端拿到的图片路径是后端返回的相对路径（/uploads/yyyy/MM/{uuid}.{ext}），
 * 直接写进 <img src>，因此这里必须同样同源代理，否则图片 404。
 * 文件路由 functions/uploads/[[path]].ts 匹配 /uploads 与 /uploads/任意子路径。
 */
import { proxyToBackend, type ProxyContext } from '../_shared/proxy'

export const onRequest = (context: ProxyContext): Promise<Response> => proxyToBackend(context)
