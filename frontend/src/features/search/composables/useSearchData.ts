/**
 * 全局搜索数据 composable（Task-C013 / F10 / M7）
 *  - 并行拉取 /api/projects?keyword= 与 /api/articles?keyword=
 *  - 结果按「项目 / 文章」两组返回，任一接口异常只清空该组，不影响另一组
 */
import { ref, watch } from 'vue'
import { fetchProjects } from '@/shared/api/project'
import { fetchArticles } from '@/shared/api/article'
import type { Article, PageResult, Project } from '@/types'

export interface UseSearchOptions {
  initialKeyword?: string
  pageSize?: number
}

export function useSearchData(options: UseSearchOptions = {}) {
  const keyword = ref<string>(options.initialKeyword ?? '')
  const size = ref(options.pageSize ?? 20)
  const projects = ref<Project[]>([])
  const articles = ref<Article[]>([])
  const projectTotal = ref(0)
  const articleTotal = ref(0)
  const loading = ref(false)

  async function load() {
    const kw = keyword.value.trim()
    if (!kw) {
      projects.value = []
      articles.value = []
      projectTotal.value = 0
      articleTotal.value = 0
      return
    }

    loading.value = true
    // 两个接口互不依赖，单独 catch，避免一个失败连带清空另一组
    const [projectRes, articleRes] = await Promise.allSettled([
      fetchProjects({ keyword: kw, current: 1, size: size.value }),
      fetchArticles({ keyword: kw, current: 1, size: size.value }),
    ])

    if (projectRes.status === 'fulfilled') {
      const data = (projectRes.value.data ?? {}) as PageResult<Project>
      projects.value = data.records ?? []
      projectTotal.value = data.total ?? 0
    } else {
      projects.value = []
      projectTotal.value = 0
    }

    if (articleRes.status === 'fulfilled') {
      const data = (articleRes.value.data ?? {}) as PageResult<Article>
      articles.value = data.records ?? []
      articleTotal.value = data.total ?? 0
    } else {
      articles.value = []
      articleTotal.value = 0
    }

    loading.value = false
  }

  function setKeyword(k: string) {
    keyword.value = k
  }

  watch(keyword, load, { immediate: true })

  return {
    keyword,
    size,
    projects,
    articles,
    projectTotal,
    articleTotal,
    loading,
    load,
    setKeyword,
  }
}
