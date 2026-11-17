import request from '@/shared/utils/request'
import type { ApiResult } from '@/types'

/** 上报结果（返回当日累计 PV / UV，便于自测） */
export interface StatsReportResult {
  date: string
  pv: number
  uv: number
}

/**
 * 上报一次页面访问。
 * 统计失败不应影响前台体验，这里吞掉异常，只做静默上报。
 */
export const reportPageView = async (path: string) => {
  try {
    await request.post<unknown, ApiResult<StatsReportResult>>('/stats/pv', { path })
  } catch {
    // 静默忽略：统计是旁路能力，失败不阻塞页面
  }
}
