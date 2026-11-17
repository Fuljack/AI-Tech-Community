import axios, { type AxiosInstance, type InternalAxiosRequestConfig } from 'axios'
import { mockAdapter } from '@/shared/utils/mock'

const request: AxiosInstance = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || '/api',
  timeout: 15000,
})

request.interceptors.request.use((config: InternalAxiosRequestConfig) => {
  const token = localStorage.getItem('admin_token')
  if (token && config.headers) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

/**
 * 业务错误格式：{ code, message, data }，由后端 GlobalExceptionHandler 统一返回。
 * 这里把后端的 code 透传到调用方，业务层用 try/catch 决定是否提示。
 */
export interface ApiError {
  status?: number
  code?: number
  message: string
}

request.interceptors.response.use(
  // 后端响应统一包了 {code,message,data}，这里把 data 透出
  (response) => response.data,
  (error) => {
    const status = error.response?.status
    const body = error.response?.data as { code?: number; message?: string } | undefined

    // 401：清 token + 跳登录（兼容两种触发方式）
    //   1) HTTP 状态码 401（如未来 nginx/网关把 BizException 转 401）
    //   2) 后端业务码 401（当前拦截器抛 BizException → GlobalExceptionHandler 转 Result.fail，HTTP 仍是 200）
    const isAuthFail = status === 401 || body?.code === 401
    if (isAuthFail) {
      localStorage.removeItem('admin_token')
      localStorage.removeItem('admin_info')
      if (typeof window !== 'undefined' && window.location.pathname.startsWith('/admin')) {
        const redirect = encodeURIComponent(window.location.pathname + window.location.search)
        if (!window.location.pathname.startsWith('/admin/login')) {
          window.location.assign(`/admin/login?redirect=${redirect}`)
        }
      }
    }

    const apiError: ApiError = {
      status,
      code: body?.code,
      message: body?.message || error.message || '请求失败',
    }
    return Promise.reject(apiError)
  },
)

if (import.meta.env.VITE_USE_MOCK === 'true') {
  request.defaults.adapter = mockAdapter
}

export default request
