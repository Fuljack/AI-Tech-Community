import request from '@/shared/utils/request'
import type {
  ApiResult,
  PageQuery,
  PageResult,
  Project,
  ProjectDetail,
} from '@/types'

export interface ProjectQuery extends PageQuery {
  category?: string
  highlight?: number
  /** 关键字搜索（标题 / 副标题 / 描述），后端 LIKE 模糊匹配 */
  keyword?: string
}

export const fetchProjects = (params: ProjectQuery = {}) =>
  request.get<unknown, ApiResult<PageResult<Project>>>('/projects', { params })

export const fetchProjectDetail = (id: number | string) =>
  request.get<unknown, ApiResult<ProjectDetail>>(`/projects/${id}`)