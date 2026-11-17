import request from '@/shared/utils/request'
import type { ApiResult } from '@/types'

/**
 * 管理端 · LLM 配置接口（Task-D018）。
 * 后端统一 HTTP 200 + 业务码，code !== 200 时转 reject，避免调用方拿 null 崩掉。
 */
export interface LlmConfig {
  enabled: boolean
  apiKeyConfigured: boolean
  /** 脱敏后的 key，如 sk-*** */
  apiKeyMasked: string
  /** db=管理端注入 / env=环境变量 / none=未配置 */
  apiKeySource: 'db' | 'env' | 'none'
  baseUrl: string
  model: string
  temperature: number
  connectTimeout: number
  firstTokenTimeout: number
  timeout: number
  updatedAt?: string
  available: boolean
}

export interface LlmConfigSavePayload {
  enabled?: boolean
  /** 留空表示不修改 */
  apiKey?: string
  clearApiKey?: boolean
  baseUrl?: string
  model?: string
  temperature?: number
}

export interface LlmTestResult {
  ok: boolean
  model: string
  baseUrl: string
  elapsedMs: number
  message: string
}

async function unwrap<T>(p: Promise<ApiResult<T>>): Promise<ApiResult<T>> {
  const res = await p
  if (res?.code !== 200) {
    throw new Error(res?.message || '请求失败')
  }
  return res
}

export const fetchLlmConfig = () =>
  unwrap(request.get<unknown, ApiResult<LlmConfig>>('/admin/llm/config'))

export const saveLlmConfig = (payload: LlmConfigSavePayload) =>
  unwrap(request.put<unknown, ApiResult<LlmConfig>>('/admin/llm/config', payload))

export const testLlmConnectivity = () =>
  unwrap(request.post<unknown, ApiResult<LlmTestResult>>('/admin/llm/test'))
