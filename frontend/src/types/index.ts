export * from '@/shared/types/api'
import type { SkillStacks } from '@/shared/types/api'

/** 教育背景条目（对齐后端 GET /api/profile） */
export interface Education {
  school?: string
  degree?: string
  period?: string
  desc?: string
}

/** 工作经历条目（对齐后端 GET /api/profile） */
export interface Experience {
  company?: string
  role?: string
  period?: string
  desc?: string
}

/**
 * 个人信息（对齐后端 GET /api/profile）
 * 见 docs/API_DOCUMENT.md § 1.1
 */
export interface Profile {
  name: string
  title: string
  avatar: string
  intro: string
  about?: string
  location?: string
  email?: string
  github?: string
  /** 关注方向 */
  focus?: string[]
  /** 三段技能栈（对齐后端 camelCase JSON 字段） */
  frontendStack?: string[]
  backendStack?: string[]
  aiStack?: string[]
  /** 教育背景 */
  education?: Education[]
  /** 工作经历 */
  experience?: Experience[]
}

/** 项目卡片列表项（对齐 GET /api/projects 列表项） */
export interface Project {
  id: number
  title: string
  subtitle?: string
  cover?: string
  category?: string
  techStack?: SkillStacks
  highlight?: 0 | 1
  createTime?: string
}

/** 项目详情（GET /api/projects/{id}，在列表项基础上扩展） */
export interface ProjectDetail extends Project {
  description?: string
  gallery?: string[]
  links?: {
    github?: string
    demo?: string
    blog?: string
  }
  updateTime?: string
}

/** 文章列表项（对齐 GET /api/articles 列表项） */
export interface Article {
  id: number
  title: string
  slug?: string
  summary?: string
  cover?: string
  category?: string
  tags?: string[]
  viewCount?: number
  readingTime?: number
  createTime?: string
}

/** 文章详情 */
export interface ArticleDetail extends Article {
  content?: string
  aiSummary?: string
  updateTime?: string
}