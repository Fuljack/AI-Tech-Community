<script setup lang="ts">
/**
 * Markdown 渲染组件
 *  - markdown-it 解析（GFM：表格 / 任务列表 / 删除线）
 *  - front-matter 自动剥离（仅当内容以 --- 开头时）
 *  - 标题锚点：h2/h3 自动加 id，供 ArticleTOC 滚动联动
 *  - 导出 headings: TocItem[] 给父组件使用
 *  - 默认关闭内联 HTML，避免 XSS（依赖未引入 DOMPurify）
 */
import { computed, ref, watch } from 'vue'
import MarkdownIt from 'markdown-it'
import frontMatter from 'front-matter'

export interface TocItem {
  id: string
  text: string
  level: 2 | 3
}

const props = withDefaults(
  defineProps<{
    /** Markdown 源文本（支持 front-matter） */
    source?: string
    /** 是否允许渲染内联 HTML（默认关闭以避免 XSS） */
    html?: boolean
    /** 是否启用链接 target=_blank */
    linkBlank?: boolean
  }>(),
  {
    source: '',
    html: false,
    linkBlank: true,
  },
)

const headings = ref<TocItem[]>([])

function slugify(text: string): string {
  return text
    .toLowerCase()
    .trim()
    .replace(/\s+/g, '-')
    .replace(/[^\w\u4e00-\u9fa5-]/g, '')
}

// 兼容后端可能把换行序列化成字面量 \n（DB 字符串存储残留）
function normalize(s: string): string {
  return s.replace(/\\r\\n|\\n|\\r/g, (m) =>
    m === '\\r\\n' ? '\r\n' : m === '\\n' ? '\n' : '\r',
  )
}

const md = new MarkdownIt({
  html: props.html,
  linkify: true,
  typographer: false,
  breaks: false,
})

// 默认链接在新窗口打开
if (props.linkBlank) {
  const defaultLinkOpen =
    md.renderer.rules.link_open ||
    function (tokens, idx, options, _env, self) {
      return self.renderToken(tokens, idx, options)
    }
  md.renderer.rules.link_open = function (tokens, idx, options, _env, self) {
    const token = tokens[idx]
    const hrefIndex = token.attrIndex('href')
    if (hrefIndex >= 0) {
      const hrefAttr = token.attrs![hrefIndex][1]
      const href = typeof hrefAttr === 'string' ? hrefAttr : ''
      if (href && /^https?:\/\//.test(href)) {
        token.attrSet('target', '_blank')
        token.attrSet('rel', 'noreferrer noopener')
      }
    }
    return defaultLinkOpen(tokens, idx, options, _env, self)
  }
}

// 标题锚点：给 h2/h3 加 id，并收集到 headings
const usedIds = new Set<string>()
function uniqueId(base: string): string {
  let id = base || 'heading'
  let n = 2
  while (usedIds.has(id)) {
    id = `${base}-${n++}`
  }
  usedIds.add(id)
  return id
}

md.renderer.rules.heading_open = function (tokens, idx, options, _env, self) {
  const token = tokens[idx]
  if (token.tag === 'h2' || token.tag === 'h3') {
    const text = tokens[idx + 1]?.content ?? ''
    const base = slugify(text)
    const id = uniqueId(base)
    token.attrSet('id', id)
    // 同次解析中：后续收集
    ;(token as unknown as { __toc?: TocItem }).__toc = {
      id,
      text,
      level: token.tag === 'h2' ? 2 : 3,
    }
  }
  return self.renderToken(tokens, idx, options)
}

// 解析前置：剥 front-matter + 跑一遍 parse，并收集 headings
// 注意：md.parse() 不会触发 renderer.rules，所以这里手动遍历 tokens 收集 H2/H3 文本
function parseHeadings(raw: string): TocItem[] {
  usedIds.clear()
  const norm = normalize(raw)
  let body = norm
  if (norm.startsWith('---')) {
    try {
      body = frontMatter<unknown>(norm).body
    } catch {
      body = norm
    }
  }
  const tokens = md.parse(body, {})
  const items: TocItem[] = []
  const localIds = new Set<string>()
  for (let i = 0; i < tokens.length; i++) {
    const t = tokens[i]
    if (t.type === 'heading_open' && (t.tag === 'h2' || t.tag === 'h3')) {
      const inline = tokens[i + 1]
      const text = (inline && inline.content) || ''
      const base = slugify(text)
      let id = base || 'heading'
      let n = 2
      while (localIds.has(id)) id = `${base}-${n++}`
      localIds.add(id)
      items.push({ id, text, level: t.tag === 'h2' ? 2 : 3 })
    }
  }
  return items
}

const content = computed(() => {
  const raw = normalize(props.source || '')
  let body = raw
  if (raw.startsWith('---')) {
    try {
      body = frontMatter<unknown>(raw).body
    } catch {
      body = raw
    }
  }
  return md.render(body)
})

// 源变化时刷新 headings + 通知父组件（emit 比 expose 更适合这种「派生数据流」场景）
const emit = defineEmits<{
  (e: 'update:headings', value: TocItem[]): void
}>()

watch(
  () => props.source,
  (raw) => {
    const items = parseHeadings(raw ?? '')
    headings.value = items
    emit('update:headings', items)
  },
  { immediate: true },
)

/**
 * 正文图片加载失败兜底（统一占位，不留破图）。
 * 正文由 v-html 注入，无法套 AppImage，这里在容器上以捕获阶段监听 error，
 * 命中 HTMLImageElement 后原地替换成占位块；已处理过的打标记避免重复替换。
 */
function onImgError(evt: Event) {
  const el = evt.target
  if (!(el instanceof HTMLImageElement)) return
  if (el.dataset.fallbackApplied === '1') return
  el.dataset.fallbackApplied = '1'
  const ph = document.createElement('div')
  ph.className = 'md-img-placeholder'
  ph.textContent = '图片加载失败（可在管理后台上传后重新插入）'
  el.replaceWith(ph)
}
</script>

<template>
  <!-- 文章正文样式 -->
  <!-- 图片加载失败兜底：v-html 内的 img 无法用组件包裹，改用捕获阶段委托，
       error 事件不冒泡但会在捕获阶段经过容器，据此把破图替换为统一占位块 -->
  <div class="markdown-body" v-html="content" @error.capture="onImgError" />
</template>

<style scoped>
.markdown-body {
  color: #0f172a;
  font-size: 16px;
  line-height: 1.75;
  max-width: 70ch;
}

/* 暗色模式（Task-C014）：Markdown 内容是 v-html 注入的，
   Tailwind 的 dark: 变体作用不到，所以这里用 :global(.dark) 覆盖 */
:global(html.dark) .markdown-body {
  color: #e2e8f0;
}

.markdown-body :deep(h1) {
  font-size: 1.875rem;
  font-weight: 700;
  letter-spacing: -0.01em;
  margin: 1.5em 0 0.75em;
  line-height: 1.2;
}

.markdown-body :deep(h2) {
  font-size: 1.5rem;
  font-weight: 700;
  letter-spacing: -0.01em;
  margin: 2em 0 0.75em;
  padding-top: 0.5em;
  line-height: 1.2;
  border-top: 1px solid #e5e7eb;
  scroll-margin-top: 80px;
}

.markdown-body :deep(h3) {
  font-size: 1.25rem;
  font-weight: 600;
  margin: 1.5em 0 0.5em;
  line-height: 1.3;
  scroll-margin-top: 80px;
}

.markdown-body :deep(p) {
  margin: 0.75em 0;
}

.markdown-body :deep(ul),
.markdown-body :deep(ol) {
  margin: 0.75em 0;
  padding-left: 1.5em;
}

.markdown-body :deep(li) {
  margin: 0.25em 0;
}

.markdown-body :deep(a) {
  color: #047857;
  text-decoration: underline;
  text-underline-offset: 2px;
}

.markdown-body :deep(a):hover {
  color: #059669;
}

.markdown-body :deep(code) {
  background: #f1f5f9;
  border-radius: 4px;
  padding: 0.15em 0.4em;
  font-family: 'JetBrains Mono', 'Fira Code', Menlo, monospace;
  font-size: 0.9em;
  color: #0f172a;
}

.markdown-body :deep(pre) {
  background: #0f172a;
  color: #e2e8f0;
  border-radius: 8px;
  padding: 1em 1.25em;
  overflow-x: auto;
  margin: 1em 0;
  font-size: 0.9em;
  line-height: 1.6;
}

.markdown-body :deep(pre code) {
  background: transparent;
  padding: 0;
  color: inherit;
  font-size: inherit;
}

.markdown-body :deep(blockquote) {
  border-left: 3px solid #10b981;
  background: #f7f8fa;
  padding: 0.75em 1em;
  margin: 1em 0;
  color: #475569;
}

.markdown-body :deep(table) {
  width: 100%;
  border-collapse: collapse;
  margin: 1em 0;
  font-size: 0.95em;
}

.markdown-body :deep(th),
.markdown-body :deep(td) {
  border: 1px solid #e5e7eb;
  padding: 0.5em 0.75em;
  text-align: left;
}

.markdown-body :deep(th) {
  background: #f7f8fa;
  font-weight: 600;
}

.markdown-body :deep(hr) {
  border: none;
  border-top: 1px solid #e5e7eb;
  margin: 2em 0;
}

.markdown-body :deep(img) {
  max-width: 100%;
  height: auto;
  border-radius: 6px;
  margin: 1em 0;
}

/* 正文图片加载失败后的统一占位（由 onImgError 生成，非 scoped 元素需 :deep） */
.markdown-body :deep(.md-img-placeholder) {
  display: flex;
  align-items: center;
  justify-content: center;
  min-height: 96px;
  margin: 1em 0;
  border: 1px dashed #cbd5e1;
  border-radius: 6px;
  background: #f1f5f9;
  color: #94a3b8;
  font-size: 13px;
}

.markdown-body :deep(strong) {
  font-weight: 600;
  color: #0f172a;
}

/* ===== 暗色模式覆盖 ===== */

:global(html.dark) .markdown-body :deep(h2) {
  border-top-color: #334155;
}

:global(html.dark) .markdown-body :deep(a) {
  color: #34d399;
}

:global(html.dark) .markdown-body :deep(a):hover {
  color: #6ee7b7;
}

:global(html.dark) .markdown-body :deep(code) {
  background: #1e293b;
  color: #e2e8f0;
}

:global(html.dark) .markdown-body :deep(pre) {
  background: #020617;
  color: #e2e8f0;
}

:global(html.dark) .markdown-body :deep(blockquote) {
  background: #1e293b;
  color: #cbd5e1;
}

:global(html.dark) .markdown-body :deep(th),
:global(html.dark) .markdown-body :deep(td) {
  border-color: #334155;
}

:global(html.dark) .markdown-body :deep(th) {
  background: #1e293b;
}

:global(html.dark) .markdown-body :deep(hr) {
  border-top-color: #334155;
}

:global(html.dark) .markdown-body :deep(strong) {
  color: #f1f5f9;
}
</style>