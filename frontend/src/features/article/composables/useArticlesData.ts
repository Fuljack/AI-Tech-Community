/**
 * 博客文章列表数据 composable（Task-B007 / F04）
 *  - 拉取 /api/articles，支持分类 / 标签 / 关键字 + 分页
 *  - 任一异常只置空 records，不阻塞页面
 */
import { ref, watch } from 'vue'
import { fetchArticles } from '@/shared/api/article'
import type { Article, PageResult } from '@/types'

export interface UseArticlesOptions {
  initialCategory?: string
  initialTag?: string
  initialKeyword?: string
  pageSize?: number
}

export function useArticlesData(options: UseArticlesOptions = {}) {
  const category = ref<string>(options.initialCategory ?? '')
  const tag = ref<string>(options.initialTag ?? '')
  const keyword = ref<string>(options.initialKeyword ?? '')
  const current = ref(1)
  const size = ref(options.pageSize ?? 10)
  const records = ref<Article[]>([])
  const total = ref(0)
  const loading = ref(false)

  async function load() {
    loading.value = true
    try {
      const res = await fetchArticles({
        current: current.value,
        size: size.value,
        category: category.value || undefined,
        tag: tag.value || undefined,
        keyword: keyword.value || undefined,
      })
      const data = (res.data ?? {}) as PageResult<Article>
      records.value = data.records ?? []
      total.value = data.total ?? 0
    } catch {
      records.value = []
      total.value = 0
    } finally {
      loading.value = false
    }
  }

  function setCategory(c: string) {
    category.value = c
    current.value = 1
  }
  function setTag(t: string) {
    tag.value = t
    current.value = 1
  }
  function setKeyword(k: string) {
    keyword.value = k
    current.value = 1
  }
  function setPage(p: number) {
    current.value = p
  }

  watch([category, tag, keyword, current], load, { immediate: true })

  return {
    category,
    tag,
    keyword,
    current,
    size,
    records,
    total,
    loading,
    load,
    setCategory,
    setTag,
    setKeyword,
    setPage,
  }
}
