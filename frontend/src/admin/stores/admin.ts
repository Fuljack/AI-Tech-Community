import { defineStore } from 'pinia'
import { ref } from 'vue'

export interface AdminInfo {
  id?: number
  username?: string
  nickname?: string
}

const TOKEN_KEY = 'admin_token'
const ADMIN_KEY = 'admin_info'

function readAdmin(): AdminInfo | null {
  try {
    const raw = localStorage.getItem(ADMIN_KEY)
    return raw ? (JSON.parse(raw) as AdminInfo) : null
  } catch {
    return null
  }
}

/**
 * 管理端登录态：
 *  - token 持久化到 localStorage（刷新页面不丢失）
 *  - admin 信息持久化到 localStorage
 *  - 路由守卫 / axios 拦截器都从这里读 token
 */
export const useAdminStore = defineStore('admin', () => {
  const token = ref<string | null>(localStorage.getItem(TOKEN_KEY))
  const admin = ref<AdminInfo | null>(readAdmin())
  const expiresIn = ref<number>(0)

  function setSession(payload: { token: string; admin: AdminInfo; expiresIn?: number }) {
    token.value = payload.token
    admin.value = payload.admin
    expiresIn.value = payload.expiresIn ?? 0
    localStorage.setItem(TOKEN_KEY, payload.token)
    localStorage.setItem(ADMIN_KEY, JSON.stringify(payload.admin))
  }

  function clear() {
    token.value = null
    admin.value = null
    expiresIn.value = 0
    localStorage.removeItem(TOKEN_KEY)
    localStorage.removeItem(ADMIN_KEY)
  }

  /** 是否已登录 */
  function isAuthenticated(): boolean {
    return !!token.value
  }

  return { token, admin, expiresIn, setSession, clear, isAuthenticated }
})
