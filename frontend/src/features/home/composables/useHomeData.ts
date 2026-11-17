/**
 * 首页数据：并行拉取 Profile / 亮点项目 / 最新文章
 * 任一失败不阻塞整体渲染，只把对应字段置空，由 UI 渲染兜底文案。
 */
import { ref } from 'vue'
import { fetchProfile } from '@/shared/api/profile'
import { fetchProjects } from '@/shared/api/project'
import { fetchArticles } from '@/shared/api/article'
import type { Article, Profile, Project, SkillStacks } from '@/types'

const EMPTY_STACKS: SkillStacks = { frontend: [], backend: [], ai: [] }

export function useHomeData() {
  const profile = ref<Profile | null>(null)
  const projects = ref<Project[]>([])
  const articles = ref<Article[]>([])
  const loading = ref(true)

  const stacks = (): SkillStacks => ({
    frontend: profile.value?.frontendStack ?? EMPTY_STACKS.frontend,
    backend: profile.value?.backendStack ?? EMPTY_STACKS.backend,
    ai: profile.value?.aiStack ?? EMPTY_STACKS.ai,
  })

  async function load() {
    loading.value = true
    const [p, proj, art] = await Promise.allSettled([
      fetchProfile(),
      fetchProjects({ highlight: 1, size: 6, current: 1 }),
      fetchArticles({ size: 4, current: 1 }),
    ])
    if (p.status === 'fulfilled') profile.value = p.value.data
    if (proj.status === 'fulfilled') projects.value = proj.value.data?.records ?? []
    if (art.status === 'fulfilled') articles.value = art.value.data?.records ?? []
    loading.value = false
  }

  return { profile, projects, articles, loading, stacks, load }
}