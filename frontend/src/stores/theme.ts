import { defineStore } from 'pinia'
import { computed, ref } from 'vue'

export type ThemeMode = 'light' | 'dark'
export type ThemePreference = ThemeMode | 'system'

export const THEME_STORAGE_KEY = 'theme_preference'

/** 读取用户偏好（'light' | 'dark' | 'system'） */
export function readPreference(): ThemePreference {
  try {
    const raw = localStorage.getItem(THEME_STORAGE_KEY)
    return raw === 'light' || raw === 'dark' || raw === 'system' ? raw : 'system'
  } catch {
    return 'system'
  }
}

/** 操作系统是否偏好暗色 */
export function systemPrefersDark(): boolean {
  return (
    typeof window !== 'undefined' &&
    typeof window.matchMedia === 'function' &&
    window.matchMedia('(prefers-color-scheme: dark)').matches
  )
}

/** 由偏好 + 系统偏好解析出实际生效的主题 */
export function resolveTheme(preference: ThemePreference): ThemeMode {
  if (preference === 'system') return systemPrefersDark() ? 'dark' : 'light'
  return preference
}

/**
 * 把主题写到 <html> 上。
 * Tailwind 配置为 darkMode: 'class'，所以只需要切 .dark 类名。
 * 同步 color-scheme，让浏览器原生控件（滚动条 / 表单）跟着变。
 */
export function applyThemeClass(theme: ThemeMode) {
  if (typeof document === 'undefined') return
  const root = document.documentElement
  root.classList.toggle('dark', theme === 'dark')
  root.style.colorScheme = theme
}

/**
 * 主题偏好（Task-C014 / M12 / F12）
 *  - 三种偏好：light / dark / system（system 跟随操作系统）
 *  - 偏好持久化到 localStorage，刷新不丢失
 *  - 实际生效的类名挂在 <html> 上（Tailwind darkMode: 'class'）
 *
 * 首屏防闪：index.html 里有一段内联同步脚本，在 Vue 加载前就把 .dark 挂上；
 * 这里只是把同一套逻辑收进 store，供切换按钮与后续读取使用。
 */
export const useThemeStore = defineStore('theme', () => {
  const preference = ref<ThemePreference>(readPreference())
  const systemDark = ref(systemPrefersDark())

  /** 实际生效的主题 */
  const theme = computed<ThemeMode>(() =>
    preference.value === 'system'
      ? systemDark.value
        ? 'dark'
        : 'light'
      : preference.value,
  )

  const isDark = computed(() => theme.value === 'dark')

  function setPreference(next: ThemePreference) {
    preference.value = next
    try {
      localStorage.setItem(THEME_STORAGE_KEY, next)
    } catch {
      // localStorage 不可用时忽略：主题仍然会在本次会话内生效
    }
    applyThemeClass(theme.value)
  }

  /** 切换亮 / 暗（在 light / dark 之间切换，与 system 无关） */
  function toggle() {
    setPreference(isDark.value ? 'light' : 'dark')
  }

  /** 跟随操作系统偏好变化 */
  function watchSystem() {
    if (typeof window === 'undefined' || typeof window.matchMedia !== 'function') return
    const mq = window.matchMedia('(prefers-color-scheme: dark)')
    const onChange = (e: MediaQueryListEvent) => {
      systemDark.value = e.matches
      if (preference.value === 'system') applyThemeClass(resolveTheme('system'))
    }
    if (typeof mq.addEventListener === 'function') mq.addEventListener('change', onChange)
    else if (typeof mq.addListener === 'function') mq.addListener(onChange)
  }

  /** 挂载后同步一次：确保 store 状态与 DOM 上的类名一致 */
  function initTheme() {
    systemDark.value = systemPrefersDark()
    applyThemeClass(theme.value)
    watchSystem()
    watchPrint()
  }

  /**
   * 打印时临时摘掉 .dark 类名，打印结束再恢复。
   *
   * Tailwind 的 dark: 变体是 `.dark .dark\:xxx` 的形式，去掉 <html> 上的 .dark
   * 就能让整棵子树回落到亮色 —— 比逐个元素写 print: 覆盖可靠得多。
   * 简历页的 PDF 导出（html2pdf）复用同一套逻辑。
   */
  function withoutDark<T>(fn: () => T): T {
    const root = document.documentElement
    const wasDark = root.classList.contains('dark')
    if (wasDark) root.classList.remove('dark')
    try {
      return fn()
    } finally {
      if (wasDark) root.classList.add('dark')
    }
  }

  /** 浏览器打印（window.print）前后自动切回亮色 */
  function watchPrint() {
    if (typeof window === 'undefined') return
    window.addEventListener('beforeprint', () => {
      document.documentElement.classList.remove('dark')
    })
    window.addEventListener('afterprint', () => {
      applyThemeClass(theme.value)
    })
  }

  return {
    preference,
    theme,
    isDark,
    systemDark,
    setPreference,
    toggle,
    initTheme,
    withoutDark,
  }
})
