import request from '@/utils/request'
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
}

export const fetchProjects = (params: ProjectQuery = {}) =>
  request.get<unknown, ApiResult<PageResult<Project>>>('/projects', { params })

export const fetchProjectDetail = (id: number | string) =>
  request.get<unknown, ApiResult<ProjectDetail>>(`/projects/${id}`)