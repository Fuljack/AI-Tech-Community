/**
 * SEO 工具（Day 10 / SEO 动态 title & description）
 * - applyDocumentTitle：改写 document.title（「页面标题 - 站点名」）并同步 <meta name="description">
 * - 站点名取 useSiteStore（/api/profile 缓存）；未加载时先触发加载，加载完成后用真实站点名补全标题
 */
import { useSiteStore } from '@/shared/stores/site'

// 站点名兜底：profile 接口不可用时使用（与 index.html 静态 <title> 保持一致）
const SITE_NAME_FALLBACK = '袁正宇'

/** 创建或更新 <meta name="description">（head 中不存在则插入） */
function upsertMetaDescription(description?: string) {
  let el = document.head.querySelector<HTMLMetaElement>('meta[name="description"]')
  if (!el) {
    el = document.createElement('meta')
    el.name = 'description'
    document.head.appendChild(el)
  }
  el.content = description ?? ''
}

/**
 * 把 Markdown 长文本清洗为适合放 <meta name="description"> 的纯文本摘要。
 * - 去除代码块 / 行内代码 / 图片 / 链接语法 / 标题与列表标记符号
 * - 压缩空白后返回，调用方可自行 slice 截断
 */
export function cleanTextForMeta(md?: string, maxLen = 160): string {
  return (md ?? '')
    .replace(/```[\s\S]*?```/g, ' ')
    .replace(/`[^`]*`/g, ' ')
    .replace(/!\[[^\]]*\]\([^)]*\)/g, ' ')
    .replace(/\[([^\]]*)\]\([^)]*\)/g, '$1')
    .replace(/[#>*_\-]+/g, ' ')
    .replace(/\s+/g, ' ')
    .trim()
    .slice(0, maxLen)
}

/**
 * 应用 SEO 标题与描述。
 * @param pageTitle   页面标题（如「项目作品」）
 * @param description 页面描述（缺省时清空，避免残留上一页的描述）
 */
export function applyDocumentTitle(pageTitle: string, description?: string) {
  upsertMetaDescription(description)

  const site = useSiteStore()
  const build = () => {
    document.title = `${pageTitle} - ${site.name || SITE_NAME_FALLBACK}`
  }

  if (site.name) {
    build()
  } else {
    // 站点名尚未加载：先加载，成功后再用真实站点名补全（失败用兜底名）
    site.load().then(build).catch(build)
  }
}
