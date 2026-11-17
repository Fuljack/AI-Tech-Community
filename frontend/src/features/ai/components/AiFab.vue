<script setup lang="ts">
/**
 * 小小袁 · 悬浮入口（AiFab）
 *
 * 全站唯一的 AI 助手入口（Task-D017-3）：52px 圆球固定在右下角，点击唤起对话面板。
 * 视觉遵守 docs/UI_DESIGN.md「浮动入口（FAB）」一节：
 *  - 深底 + 1px emerald 描边 + emerald 图标，无渐变、无发光、无彩色阴影
 *  - 唯一允许的循环动效：1px 外环 opacity 呼吸（3.2s，只动 opacity，不动 scale / box-shadow）
 *  - hover / 面板展开时暂停呼吸，生成中切换 1.6s 快呼吸
 *  - prefers-reduced-motion 下关闭动画，保留静态描边
 */
import { defineAsyncComponent, onBeforeUnmount, onMounted, ref } from 'vue'

/**
 * 面板延迟加载：面板内含完整对话逻辑（约 27 KB），不该进首屏 chunk。
 * 组件挂载后在空闲时预取，首次点击基本即开即用。
 */
const AiChatPanel = defineAsyncComponent(() => import('@/features/ai/components/AiChatPanel.vue'))

/** 首次进入提示条只出现一次（按浏览器记住） */
const HINT_STORAGE_KEY = 'xy_ai_fab_hint_v1'

const open = ref(false)
const streaming = ref(false)
const hintVisible = ref(false)
const fabEl = ref<HTMLButtonElement | null>(null)

let hintTimer: ReturnType<typeof setTimeout> | null = null
let hideTimer: ReturnType<typeof setTimeout> | null = null
let prefetchTimer: ReturnType<typeof setTimeout> | null = null
let idleHandle: number | null = null

/** 打开面板：输入框焦点由面板自身在 onMounted 时接管 */
function openPanel() {
  open.value = true
  dismissHint()
}

function closePanel() {
  open.value = false
  streaming.value = false
  // 等面板卸载完成再把焦点移回球体，避免焦点落到 body
  requestAnimationFrame(() => fabEl.value?.focus())
}

function toggle() {
  if (open.value) closePanel()
  else openPanel()
}

function onStreaming(value: boolean) {
  streaming.value = value
}

// ------------------------------------------------------------------
// 首次提示条：进入 1.2s 淡入，停留 8s 后淡出，写 localStorage 记一次
// ------------------------------------------------------------------

function showHintOnce() {
  let seen = false
  try {
    seen = window.localStorage.getItem(HINT_STORAGE_KEY) === '1'
  } catch {
    // 隐私模式下 localStorage 不可用：不弹提示，静默降级
    return
  }
  if (seen) return

  hintTimer = setTimeout(() => {
    hintVisible.value = true
    hideTimer = setTimeout(dismissHint, 8000)
  }, 1200)
}

function dismissHint() {
  if (hintTimer) {
    clearTimeout(hintTimer)
    hintTimer = null
  }
  if (hideTimer) {
    clearTimeout(hideTimer)
    hideTimer = null
  }
  if (!hintVisible.value) return
  hintVisible.value = false
  try {
    window.localStorage.setItem(HINT_STORAGE_KEY, '1')
  } catch {
    // 忽略写入失败
  }
}

// ------------------------------------------------------------------
// 生命周期
// ------------------------------------------------------------------

onMounted(() => {
  showHintOnce()

  // 空闲时预取面板与其 Markdown 渲染器（markdown-it 约 290 KB chunk），点开即用即现
  const prefetch = () => {
    void import('@/features/ai/components/AiChatPanel.vue')
    void import('@/shared/components/MarkdownViewer.vue')
  }
  if ('requestIdleCallback' in window) {
    idleHandle = window.requestIdleCallback(prefetch, { timeout: 3000 })
  } else {
    prefetchTimer = setTimeout(prefetch, 2000)
  }
})

onBeforeUnmount(() => {
  if (hintTimer) clearTimeout(hintTimer)
  if (hideTimer) clearTimeout(hideTimer)
  if (prefetchTimer) clearTimeout(prefetchTimer)
  if (idleHandle !== null && 'cancelIdleCallback' in window) window.cancelIdleCallback(idleHandle)
})
</script>

<template>
  <div class="print:hidden">
    <AiChatPanel v-if="open" @close="closePanel" @streaming="onStreaming" />

    <!-- 首次进入提示条：球体左侧，8s 后淡出 -->
    <Transition name="xy-hint">
      <div
        v-if="hintVisible && !open"
        class="xy-hint"
        role="status"
        aria-live="polite"
      >
        我是小小袁 · AI 助手
      </div>
    </Transition>

    <button
      ref="fabEl"
      type="button"
      class="xy-fab"
      :class="{ 'xy-fab--active': open, 'xy-fab--streaming': streaming }"
      :aria-label="open ? '关闭小小袁 AI 助手' : '打开小小袁 AI 助手'"
      :aria-expanded="open"
      aria-controls="xy-ai-panel"
      aria-haspopup="dialog"
      @click="toggle"
    >
      <!-- 1px 外环：唯一允许的循环动画（opacity 呼吸） -->
      <span aria-hidden="true" class="xy-fab__ring" />

      <!-- 图标：气泡 + 四角星芒（展开后变为关闭） -->
      <span aria-hidden="true" class="xy-fab__icon">
        <svg
          v-if="!open"
          width="24"
          height="24"
          viewBox="0 0 24 24"
          fill="none"
          stroke="currentColor"
          stroke-width="1.75"
          stroke-linecap="round"
          stroke-linejoin="round"
        >
          <path d="M21 11.5a8.38 8.38 0 0 1-.9 3.8 8.5 8.5 0 0 1-7.6 4.7 8.38 8.38 0 0 1-3.8-.9L3 21l1.9-5.7a8.38 8.38 0 0 1-.9-3.8 8.5 8.5 0 0 1 4.7-7.6 8.38 8.38 0 0 1 3.8-.9h.5a8.48 8.48 0 0 1 8 8v.5z" />
          <path d="M12 8.6l1.1 2.3 2.3 1.1-2.3 1.1L12 15.4l-1.1-2.3L8.6 12l2.3-1.1z" />
        </svg>
        <svg
          v-else
          width="22"
          height="22"
          viewBox="0 0 24 24"
          fill="none"
          stroke="currentColor"
          stroke-width="1.75"
          stroke-linecap="round"
          stroke-linejoin="round"
        >
          <path d="M18 6 6 18M6 6l12 12" />
        </svg>
      </span>
    </button>
  </div>
</template>

<style scoped>
.xy-fab {
  position: fixed;
  right: 1.5rem;
  bottom: 1.5rem;
  z-index: 40;
  display: flex;
  align-items: center;
  justify-content: center;
  width: 52px;
  height: 52px;
  padding: 0;
  border-radius: 9999px;
  border: 1px solid rgba(16, 185, 129, 0.3);
  background-color: #0f172a;
  color: #34d399;
  box-shadow: 0 1px 2px rgba(15, 23, 42, 0.04);
  cursor: pointer;
  transition:
    border-color 200ms cubic-bezier(0.4, 0, 0.2, 1),
    box-shadow 200ms cubic-bezier(0.4, 0, 0.2, 1),
    transform 150ms cubic-bezier(0.4, 0, 0.2, 1);
}

:global(.dark) .xy-fab {
  background-color: #1e293b;
  border-color: rgba(16, 185, 129, 0.28);
}

.xy-fab:hover {
  border-color: rgba(16, 185, 129, 0.5);
  box-shadow: 0 4px 12px rgba(15, 23, 42, 0.08);
  transform: translateY(-2px);
}

.xy-fab:active {
  transform: translateY(0);
}

.xy-fab:focus-visible {
  outline: none;
  box-shadow: 0 0 0 2px #fff, 0 0 0 4px rgba(16, 185, 129, 0.6);
}

:global(.dark) .xy-fab:focus-visible {
  box-shadow: 0 0 0 2px #0f172a, 0 0 0 4px rgba(16, 185, 129, 0.6);
}

.xy-fab__icon {
  display: flex;
  align-items: center;
  justify-content: center;
  transition: color 200ms cubic-bezier(0.4, 0, 0.2, 1);
}

/* 呼吸外环：只动 opacity，区间 0.2 ↔ 0.85，周期 3.2s */
.xy-fab__ring {
  position: absolute;
  inset: -1px;
  border-radius: inherit;
  border: 1px solid rgba(52, 211, 153, 0.7);
  pointer-events: none;
  animation: xy-breath 3.2s cubic-bezier(0.4, 0, 0.2, 1) infinite;
}

@keyframes xy-breath {
  0%,
  100% {
    opacity: 0.2;
  }
  50% {
    opacity: 0.85;
  }
}

/* 暗色下峰值压到 0.7，避免在深色背景上过亮 */
:global(.dark) .xy-fab__ring {
  animation-name: xy-breath-dark;
}

@keyframes xy-breath-dark {
  0%,
  100% {
    opacity: 0.18;
  }
  50% {
    opacity: 0.7;
  }
}

/* hover 暂停呼吸，描边提亮（交互反馈由静态描边承担） */
.xy-fab:hover .xy-fab__ring {
  animation-play-state: paused;
  opacity: 0.75;
}

/* 面板展开期间暂停 */
.xy-fab--active .xy-fab__ring {
  animation-play-state: paused;
  opacity: 0.45;
}

/* 生成中：节奏翻倍，提示「正在说话」 */
.xy-fab--streaming .xy-fab__ring {
  animation-duration: 1.6s;
}

/* 首次提示条 */
.xy-hint {
  position: fixed;
  right: calc(1.5rem + 52px + 8px);
  bottom: calc(1.5rem + 14px);
  z-index: 40;
  padding: 0.25rem 0.5rem;
  border: 1px solid #e2e8f0;
  border-radius: 6px;
  background-color: #fff;
  color: #0f172a;
  font-size: 12px;
  line-height: 1.4;
  white-space: nowrap;
  box-shadow: 0 1px 2px rgba(15, 23, 42, 0.04);
  pointer-events: none;
}

:global(.dark) .xy-hint {
  border-color: #334155;
  background-color: #1e293b;
  color: #e2e8f0;
}

.xy-hint-enter-active {
  transition: opacity 1.2s cubic-bezier(0.4, 0, 0.2, 1);
}

.xy-hint-leave-active {
  transition: opacity 400ms cubic-bezier(0.4, 0, 0.2, 1);
}

.xy-hint-enter-from,
.xy-hint-leave-to {
  opacity: 0;
}

/* 移动端：56px，边距收紧；提示条改到球体上方 */
@media (max-width: 639.98px) {
  .xy-fab {
    right: 1.25rem;
    bottom: 1.25rem;
    width: 56px;
    height: 56px;
  }

  .xy-hint {
    right: 1.25rem;
    bottom: calc(1.25rem + 56px + 10px);
  }
}

/* 降低动效偏好：关闭呼吸，保留静态描边 */
@media (prefers-reduced-motion: reduce) {
  .xy-fab {
    transition: none;
  }

  .xy-fab:hover {
    transform: none;
  }

  .xy-fab__ring {
    animation: none;
    opacity: 0.5;
  }

  .xy-hint-enter-active,
  .xy-hint-leave-active {
    transition: none;
  }
}
</style>
