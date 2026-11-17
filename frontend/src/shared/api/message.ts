import request from '@/shared/utils/request'
import type { ApiResult, PageQuery, PageResult } from '@/types'

export interface MessageQuery extends PageQuery {
  targetType?: 'home' | 'article'
  targetId?: number
}

/** 留言提交载荷 */
export interface MessageSavePayload {
  nickname: string
  email?: string
  content: string
  targetType: 'home' | 'article'
  targetId?: number
}

/** 留言条目（前台列表不含 email / ip） */
export interface MessageItem {
  id: number
  nickname: string
  content: string
  targetType?: string
  targetId?: number
  status?: number
  createTime?: string
}

/**
 * 后端统一用 HTTP 200 + 业务码返回失败（如 400 参数校验失败、429 限流），
 * 这里统一转成 reject，避免调用方拿到 null 后把它当成成功处理。
 * 与 api/admin.ts 的 unwrap 同款逻辑。
 */
async function unwrap<T>(p: Promise<ApiResult<T>>): Promise<ApiResult<T>> {
  const res = await p
  if (res?.code !== 200) {
    throw new Error(res?.message || '请求失败')
  }
  return res
}

export const fetchMessages = (params: MessageQuery = {}) =>
  unwrap(request.get<unknown, ApiResult<PageResult<MessageItem>>>('/messages', { params }))

export const createMessage = (payload: MessageSavePayload) =>
  unwrap(request.post<unknown, ApiResult<MessageItem>>('/messages', payload))
