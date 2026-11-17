import { defineStore } from 'pinia'
import { ref } from 'vue'
import { fetchProfile } from '@/shared/api/profile'

/**
 * 站点基础信息（当前只存站点名）。
 * 导航栏与页脚都需要站点名，放在 store 里避免每个页面各拉一次 profile 接口。
 */
export const useSiteStore = defineStore('site', () => {
  const name = ref<string>('')

  async function load() {
    if (name.value) return
    try {
      const res = await fetchProfile()
      name.value = res.data?.name ?? ''
    } catch {
      // 站点名取不到时留空，不影响导航渲染
    }
  }

  return { name, load }
})
