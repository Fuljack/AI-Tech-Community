import request from '@/shared/utils/request'
import type { ApiResult } from '@/shared/types/api'

export interface LoginPayload {
  username: string
  password: string
}

export interface LoginResult {
  token: string
  expiresIn: number
  admin: {
    id?: number
    username?: string
    nickname?: string
  }
}

/** POST /api/auth/login  登录（公开） */
export async function login(payload: LoginPayload) {
  const res = await request.post<ApiResult<LoginResult>, ApiResult<LoginResult>>(
    '/auth/login',
    payload,
  )
  // 后端统一用 HTTP 200 + 业务码返回失败（如 40001 用户名或密码错误），
  // 这里转成 reject，避免调用方直接读到 null。
  if (res?.code !== 200 || !res?.data?.token) {
    throw new Error(res?.message || '登录失败')
  }
  return res
}

/** POST /api/auth/logout  退出（客户端丢 token 即可，服务端只返回成功） */
export function logout() {
  return request.post<ApiResult<null>, ApiResult<null>>('/auth/logout')
}
