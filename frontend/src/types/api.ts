/**
 * 通用 API 响应结构（与后端 Result<T> 对齐）
 */
export interface ApiResult<T = unknown> {
  code: number
  message: string
  data: T
}

/**
 * 列表分页查询参数。
 * 后端约定参数名：current / size（参见 API_DOCUMENT.md § 2.1）
 */
export interface PageQuery {
  current?: number
  size?: number
}

/** 分页结果（与后端 PageResult 对齐：records/total/current/size） */
export interface PageResult<T> {
  records: T[]
  total: number
  current: number
  size: number
}

/** 技能栈分组（三段式：前端 / 后端 / AI） */
export interface SkillStacks {
  frontend: string[]
  backend: string[]
  ai: string[]
}