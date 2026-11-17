/**
 * 本地 mock 数据：仅在 VITE_USE_MOCK=true 时生效。
 * 用于 Task-A003（数据库 + 种子数据）完成前的首页联调。
 * 后端接口就绪后关闭开关即可。
 */
import type {
  AxiosAdapter,
  AxiosResponse,
  InternalAxiosRequestConfig,
} from 'axios'
import type { Article, Profile, Project } from '@/types'

const ok = <T>(data: T, config: InternalAxiosRequestConfig): AxiosResponse => ({
  data: { code: 200, message: 'ok', data },
  status: 200,
  statusText: 'OK',
  headers: {},
  config,
  request: {},
})

const profile: Profile = {
  name: '袁正宇',
  title: 'Software Engineer · 全栈 / AI 应用',
  avatar: 'https://api.dicebear.com/7.x/avataaars/svg?seed=yzy',
  intro: '关注 Vue3 / AI 应用 / 全栈开发，热爱把个人项目做到可上线、可讲解。',
  location: '北京',
  email: 'me@example.com',
  github: 'https://github.com/yzy',
  focus: ['Vue3', 'AI 应用', '全栈开发'],
  frontendStack: ['Vue3', 'TypeScript', 'Vite', 'Pinia', 'Tailwind', 'Vue Router'],
  backendStack: ['Spring Boot 3', 'MyBatis Plus', 'MySQL 8', 'Redis', 'JWT'],
  aiStack: ['LLM API', 'Prompt Engineering', 'RAG', 'LangChain'],
}

const projects: Project[] = [
  {
    id: 1,
    title: 'AI 聊天助手',
    subtitle: 'Vue3 + Spring Boot + DeepSeek',
    cover: '',
    category: 'AI',
    techStack: {
      frontend: ['Vue3', 'TypeScript'],
      backend: ['Spring Boot', 'SSE'],
      ai: ['DeepSeek', 'Prompt'],
    },
    highlight: 1,
    createTime: '2026-08-18 10:00:00',
  },
  {
    id: 2,
    title: 'AI 社交小程序',
    subtitle: '微信云开发 + AI 回复',
    cover: '',
    category: 'MiniProgram',
    techStack: {
      frontend: ['微信小程序', '云开发'],
      backend: ['云函数'],
      ai: ['大模型 API'],
    },
    highlight: 1,
    createTime: '2026-08-10 10:00:00',
  },
  {
    id: 3,
    title: 'AI 漫画生成器',
    subtitle: 'Stable Diffusion + 自动化',
    cover: '',
    category: 'AI',
    techStack: {
      frontend: ['Vue3'],
      backend: ['FastAPI'],
      ai: ['Stable Diffusion', 'ControlNet'],
    },
    highlight: 1,
    createTime: '2026-07-28 10:00:00',
  },
  {
    id: 4,
    title: 'TTS 语音工具',
    subtitle: 'Edge-TTS + Web 播放',
    cover: '',
    category: 'Tool',
    techStack: {
      frontend: ['Vue3'],
      backend: ['Edge-TTS'],
      ai: ['TTS'],
    },
    highlight: 1,
    createTime: '2026-07-15 10:00:00',
  },
]

const articles: Article[] = [
  {
    id: 1,
    title: 'Vue3 组合式 API 实战总结',
    slug: 'vue3-composition-api',
    summary: '从 setup / ref / reactive 到自定义组合函数，梳理组合式 API 的最佳实践。',
    cover: '',
    category: 'Frontend',
    tags: ['Vue3', 'TypeScript'],
    viewCount: 1024,
    readingTime: 8,
    createTime: '2026-08-18 10:00:00',
  },
  {
    id: 2,
    title: 'Spring Boot 3 + MyBatis Plus 项目初始化',
    slug: 'springboot-mybatisplus-init',
    summary: '记录 Spring Boot 3 工程从 0 到 1 的初始化步骤与目录约定。',
    cover: '',
    category: 'Backend',
    tags: ['Spring Boot', 'MyBatis Plus'],
    viewCount: 666,
    readingTime: 6,
    createTime: '2026-08-12 10:00:00',
  },
  {
    id: 3,
    title: '极简 RAG：从关键词到 Prompt 的拼接',
    slug: 'simple-rag-prompt',
    summary: '不引入向量数据库的极简 RAG 实现：关键词路由 + 资料拼装 + Prompt 约束。',
    cover: '',
    category: 'AI',
    tags: ['RAG', 'Prompt', 'LLM'],
    viewCount: 888,
    readingTime: 10,
    createTime: '2026-08-05 10:00:00',
  },
  {
    id: 4,
    title: '微信小程序云开发实战',
    slug: 'miniprogram-cloudbase',
    summary: '云函数 + 云数据库 + 云存储，一套搞定后端。',
    cover: '',
    category: 'MiniProgram',
    tags: ['小程序', '云开发'],
    viewCount: 432,
    readingTime: 7,
    createTime: '2026-07-20 10:00:00',
  },
]

const handle = async (config: InternalAxiosRequestConfig) => {
  const url = (config.url || '').replace(/^\/api/, '')
  const params = (config.params || {}) as Record<string, unknown>

  await new Promise((r) => setTimeout(r, 150))

  if (url === '/profile') return ok(profile, config)

  if (url === '/projects') {
    const size = Number(params.size ?? 12)
    const current = Number(params.current ?? 1)
    const highlight = params.highlight
    const category = params.category
    let records = projects
    if (highlight !== undefined) records = records.filter((p) => p.highlight === Number(highlight))
    if (category) records = records.filter((p) => p.category === category)
    return ok({ records, total: records.length, current, size }, config)
  }

  if (url.startsWith('/projects/')) {
    const id = Number(url.split('/')[2])
    const p = projects.find((x) => x.id === id)
    return p ? ok(p, config) : ok(null as unknown as Project, config)
  }

  if (url === '/articles') {
    const size = Number(params.size ?? 10)
    const current = Number(params.current ?? 1)
    return ok({ records: articles, total: articles.length, current, size }, config)
  }

  if (url.startsWith('/articles/')) {
    const key = url.split('/')[2]
    const a = articles.find((x) => x.id === Number(key) || x.slug === key)
    return a ? ok(a, config) : ok(null as unknown as Article, config)
  }

  return ok(null, config)
}

export const mockAdapter: AxiosAdapter = (config) => handle(config)