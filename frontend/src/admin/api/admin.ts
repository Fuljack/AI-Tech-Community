import request from '@/shared/utils/request'
import type {
  ApiResult,
  ArticleDetail,
  PageQuery,
  PageResult,
  ProjectDetail,
  SkillStacks,
} from '@/types'

// ===== 通用 =====

export interface AdminPageQuery extends PageQuery {
  status?: number
  keyword?: string
  category?: string
  tag?: string
}

// ===== Project =====

export interface ProjectSavePayload {
  title: string
  subtitle?: string
  description?: string
  cover?: string
  category?: string
  techStack?: SkillStacks
  gallery?: string[]
  links?: {
    github?: string
    demo?: string
    blog?: string
  }
  highlight?: number
  sort?: number
  status?: number
}

export interface AdminProjectItem {
  id: number
  title: string
  subtitle?: string
  cover?: string
  category?: string
  techStack?: SkillStacks
  highlight?: number
  status?: number
  sort?: number
  createTime?: string
  updateTime?: string
}

/**
 * 后端统一用 HTTP 200 + 业务码返回失败（如 404 项目不存在、400 slug 已存在），
 * 这里统一转成 reject，避免调用方拿到 null 后崩掉。
 */
async function unwrap<T>(p: Promise<ApiResult<T>>): Promise<ApiResult<T>> {
  const res = await p
  if (res?.code !== 200) {
    throw new Error(res?.message || '请求失败')
  }
  return res
}

export const fetchAdminProjects = (params: AdminPageQuery = {}) =>
  unwrap(request.get<unknown, ApiResult<PageResult<AdminProjectItem>>>('/admin/projects', { params }))

export const fetchAdminProject = (id: number) =>
  unwrap(request.get<unknown, ApiResult<ProjectDetail>>(`/admin/projects/${id}`))

export const createAdminProject = (payload: ProjectSavePayload) =>
  unwrap(request.post<unknown, ApiResult<{ id: number }>>('/admin/projects', payload))

export const updateAdminProject = (id: number, payload: ProjectSavePayload) =>
  unwrap(request.put<unknown, ApiResult<null>>(`/admin/projects/${id}`, payload))

export const deleteAdminProject = (id: number) =>
  unwrap(request.delete<unknown, ApiResult<null>>(`/admin/projects/${id}`))

// ===== Article =====

export interface ArticleSavePayload {
  title: string
  slug: string
  summary?: string
  content: string
  cover?: string
  category?: string
  tags?: string[]
  readingTime?: number
  status?: number
  aiSummary?: string
  top?: number
  sort?: number
}

export interface AdminArticleItem {
  id: number
  title: string
  slug?: string
  summary?: string
  cover?: string
  category?: string
  tags?: string[]
  viewCount?: number
  readingTime?: number
  status?: number
  top?: number
  sort?: number
  createTime?: string
  updateTime?: string
}

export const fetchAdminArticles = (params: AdminPageQuery = {}) =>
  unwrap(request.get<unknown, ApiResult<PageResult<AdminArticleItem>>>('/admin/articles', { params }))

export const fetchAdminArticle = (id: number) =>
  unwrap(request.get<unknown, ApiResult<ArticleDetail>>(`/admin/articles/${id}`))

export const createAdminArticle = (payload: ArticleSavePayload) =>
  unwrap(request.post<unknown, ApiResult<{ id: number }>>('/admin/articles', payload))

export const updateAdminArticle = (id: number, payload: ArticleSavePayload) =>
  unwrap(request.put<unknown, ApiResult<null>>(`/admin/articles/${id}`, payload))

export const deleteAdminArticle = (id: number) =>
  unwrap(request.delete<unknown, ApiResult<null>>(`/admin/articles/${id}`))

// ===== Message =====

/** 管理端留言条目（含 email / ip，前台列表不返回） */
export interface AdminMessageItem {
  id: number
  nickname: string
  email?: string
  content: string
  targetType?: string
  targetId?: number
  ip?: string
  status?: number
  createTime?: string
}

export const fetchAdminMessages = (params: AdminPageQuery = {}) =>
  unwrap(request.get<unknown, ApiResult<PageResult<AdminMessageItem>>>('/admin/messages', { params }))

/** 切换留言显示 / 隐藏状态（0 隐藏 / 1 显示） */
export const updateAdminMessageStatus = (id: number, status: number) =>
  unwrap(request.put<unknown, ApiResult<null>>(`/admin/messages/${id}/status`, null, { params: { status } }))

// ===== Stats =====

/** 单日 PV / UV */
export interface DailyCount {
  date: string
  pv: number
  uv: number
}

/** 单页面 PV / UV */
export interface PageCount {
  path: string
  pv: number
  uv: number
}

/** 访问统计概览（对齐 GET /api/admin/stats/overview） */
export interface StatsOverview {
  date: string
  todayPv: number
  todayUv: number
  yesterdayPv: number
  yesterdayUv: number
  trend: DailyCount[]
  topPages: PageCount[]
}

export const fetchStatsOverview = () =>
  unwrap(request.get<unknown, ApiResult<StatsOverview>>('/admin/stats/overview'))
