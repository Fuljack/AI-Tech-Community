/**
 * 项目列表数据 composable（Task-B006 / F03）
 *  - 拉取 /api/projects，支持分类筛选 + 分页
 *  - 任一异常只置空 records，不阻塞页面
 */
import { ref, watch } from 'vue'
import { fetchProjects } from '@/shared/api/project'
import type { PageResult, Project } from '@/types'

export interface UseProjectsOptions {
  initialCategory?: string
  pageSize?: number
}

export function useProjectsData(options: UseProjectsOptions = {}) {
  const category = ref<string>(options.initialCategory ?? '')
  const current = ref(1)
  const size = ref(options.pageSize ?? 12)
  const records = ref<Project[]>([])
  const total = ref(0)
  const loading = ref(false)

  async function load() {
    loading.value = true
    try {
      const res = await fetchProjects({
        current: current.value,
        size: size.value,
        category: category.value || undefined,
      })
      const data = (res.data ?? {}) as PageResult<Project>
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

  function setPage(p: number) {
    current.value = p
  }

  // 监听筛选 / 页码变化自动重拉
  watch([category, current], load, { immediate: true })

  return { category, current, size, records, total, loading, load, setCategory, setPage }
}
