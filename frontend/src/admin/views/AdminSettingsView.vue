<script setup lang="ts">
/**
 * 管理端 · 系统设置（Task-D018：LLM API Key 走管理页注入）
 *  - 读取：GET /api/admin/llm/config（key 永远只回显 sk-***）
 *  - 保存：PUT /api/admin/llm/config（apiKey 留空 = 不修改；clearApiKey = 清空）
 *  - 自测：POST /api/admin/llm/test（用当前生效配置发一次极短请求）
 * 保存即时生效，无需重启后端。
 */
import { computed, onMounted, reactive, ref } from 'vue'
import {
  fetchLlmConfig,
  saveLlmConfig,
  testLlmConnectivity,
  type LlmConfig,
  type LlmTestResult,
} from '@/admin/api/setting'

const config = ref<LlmConfig | null>(null)
const loading = ref(false)
const saving = ref(false)
const testing = ref(false)
const errorMsg = ref('')
const successMsg = ref('')
const testResult = ref<LlmTestResult | null>(null)

const form = reactive({
  enabled: true,
  baseUrl: '',
  model: '',
  temperature: 0.5,
  apiKey: '',
  clearApiKey: false,
})

const SOURCE_LABEL: Record<string, string> = {
  db: '管理端注入',
  env: '环境变量兜底',
  none: '未配置',
}

const keyStatusLabel = computed(() => {
  if (!config.value) return '—'
  if (!config.value.apiKeyConfigured) return '未配置'
  return `已配置 · ${SOURCE_LABEL[config.value.apiKeySource] ?? config.value.apiKeySource}`
})

function fillForm(data: LlmConfig) {
  form.enabled = data.enabled
  form.baseUrl = data.baseUrl ?? ''
  form.model = data.model ?? ''
  form.temperature = data.temperature ?? 0.5
  form.apiKey = ''
  form.clearApiKey = false
}

async function load() {
  loading.value = true
  errorMsg.value = ''
  try {
    const res = await fetchLlmConfig()
    config.value = res.data
    fillForm(res.data)
  } catch (e) {
    errorMsg.value = (e as { message?: string })?.message ?? '读取配置失败'
  } finally {
    loading.value = false
  }
}

async function onSave() {
  errorMsg.value = ''
  successMsg.value = ''
  testResult.value = null
  const temperature = Number(form.temperature)
  if (Number.isNaN(temperature) || temperature < 0 || temperature > 2) {
    errorMsg.value = 'temperature 必须在 0 ~ 2 之间'
    return
  }
  saving.value = true
  try {
    const res = await saveLlmConfig({
      enabled: form.enabled,
      baseUrl: form.baseUrl.trim() || undefined,
      model: form.model.trim() || undefined,
      temperature,
      apiKey: form.apiKey.trim() || undefined,
      clearApiKey: form.clearApiKey || undefined,
    })
    config.value = res.data
    fillForm(res.data)
    successMsg.value = '配置已保存并即时生效'
  } catch (e) {
    errorMsg.value = (e as { message?: string })?.message ?? '保存失败'
  } finally {
    saving.value = false
  }
}

async function onTest() {
  errorMsg.value = ''
  successMsg.value = ''
  testing.value = true
  testResult.value = null
  try {
    const res = await testLlmConnectivity()
    testResult.value = res.data
  } catch (e) {
    errorMsg.value = (e as { message?: string })?.message ?? '自测请求失败'
  } finally {
    testing.value = false
  }
}

function onClearKey() {
  form.apiKey = ''
  form.clearApiKey = true
}

const inputClass =
  'w-full rounded-md border border-slate-300 bg-white px-3 py-2 text-sm text-slate-900 transition focus:border-emerald-500 focus:outline-none focus:ring-1 focus:ring-emerald-500 placeholder:text-slate-400 dark:border-slate-600 dark:bg-slate-800 dark:text-slate-100 dark:placeholder:text-slate-500'
const cardClass =
  'rounded-xl border border-slate-200 bg-white p-6 shadow-sm dark:border-slate-800 dark:bg-slate-800'
const labelClass = 'mb-1.5 block text-sm font-medium text-slate-700 dark:text-slate-300'

onMounted(load)
</script>

<template>
  <section class="mx-auto max-w-[900px] px-6 py-6">
    <div class="mb-4 flex items-center justify-between gap-4">
      <div>
        <h1 class="text-xl font-semibold">系统设置</h1>
        <p class="mt-1 text-sm text-slate-500 dark:text-slate-400">
          AI 助手的 LLM 接入参数。API Key 加密存库、只回显脱敏串，保存后即时生效，无需重启。
        </p>
      </div>
      <span
        class="shrink-0 rounded-full px-3 py-1 text-xs font-medium"
        :class="
          config?.available
            ? 'bg-emerald-50 text-emerald-700 dark:bg-emerald-500/10 dark:text-emerald-300'
            : 'bg-amber-50 text-amber-700 dark:bg-amber-500/10 dark:text-amber-300'
        "
      >
        {{ config?.available ? 'AI 通道可用' : 'AI 通道未就绪（走兜底话术）' }}
      </span>
    </div>

    <div
      v-if="errorMsg"
      class="mb-4 rounded-md border border-rose-200 bg-rose-50 px-4 py-2 text-sm text-rose-700 dark:border-rose-500/40 dark:bg-rose-500/10 dark:text-rose-300"
    >
      {{ errorMsg }}
    </div>
    <div
      v-if="successMsg"
      class="mb-4 rounded-md border border-emerald-200 bg-emerald-50 px-4 py-2 text-sm text-emerald-700 dark:border-emerald-500/40 dark:bg-emerald-500/10 dark:text-emerald-300"
    >
      {{ successMsg }}
    </div>

    <div v-if="loading" class="text-sm text-slate-500 dark:text-slate-400">加载中…</div>

    <form v-else class="space-y-6" @submit.prevent="onSave">
      <!-- API Key -->
      <div :class="cardClass">
        <div class="mb-4 flex items-center justify-between">
          <h2 class="text-sm font-semibold text-slate-800 dark:text-slate-200">API Key</h2>
          <span class="text-xs text-slate-500 dark:text-slate-400">
            {{ keyStatusLabel }} · {{ config?.apiKeyMasked || '—' }}
          </span>
        </div>

        <label :class="labelClass" for="llm-api-key">密钥</label>
        <div class="flex flex-wrap items-center gap-2">
          <input
            id="llm-api-key"
            v-model="form.apiKey"
            type="password"
            autocomplete="new-password"
            spellcheck="false"
            :class="[inputClass, 'flex-1']"
            :placeholder="
              config?.apiKeyConfigured ? '已配置，留空表示不修改' : '粘贴 API Key（如 sk-...）'
            "
          />
          <button
            type="button"
            class="rounded-md border border-slate-300 px-3 py-2 text-sm text-slate-600 transition hover:bg-slate-100 dark:border-slate-600 dark:text-slate-300 dark:hover:bg-slate-700"
            @click="onClearKey"
          >
            清空已保存 Key
          </button>
        </div>
        <p class="mt-2 text-xs text-slate-500 dark:text-slate-400">
          留空不修改；提交后 AES-256-GCM 加密入库，页面与日志仅出现 sk-***。
          <span v-if="form.clearApiKey" class="text-amber-600 dark:text-amber-400">
            已标记清空，保存后 AI 通道将不可用。
          </span>
        </p>
      </div>

      <!-- 接入参数 -->
      <div :class="cardClass">
        <h2 class="mb-4 text-sm font-semibold text-slate-800 dark:text-slate-200">接入参数</h2>

        <div class="space-y-4">
          <div>
            <label :class="labelClass" for="llm-base-url">Base URL（OpenAI 兼容）</label>
            <input
              id="llm-base-url"
              v-model="form.baseUrl"
              type="text"
              :class="inputClass"
              placeholder="https://dashscope.aliyuncs.com/compatible-mode/v1"
            />
          </div>

          <div class="grid grid-cols-1 gap-4 sm:grid-cols-2">
            <div>
              <label :class="labelClass" for="llm-model">模型</label>
              <input id="llm-model" v-model="form.model" type="text" :class="inputClass" placeholder="qwen-plus" />
            </div>
            <div>
              <label :class="labelClass" for="llm-temperature">Temperature（0 ~ 2）</label>
              <input
                id="llm-temperature"
                v-model.number="form.temperature"
                type="number"
                step="0.1"
                min="0"
                max="2"
                :class="inputClass"
              />
            </div>
          </div>

          <label class="flex items-center gap-2 text-sm text-slate-700 dark:text-slate-300">
            <input v-model="form.enabled" type="checkbox" class="h-4 w-4 accent-emerald-500" />
            AI 能力总开关（关闭后 AI 助手直接走兜底话术）
          </label>
        </div>

        <p v-if="config" class="mt-4 text-xs text-slate-400 dark:text-slate-500">
          最后更新：{{ config.updatedAt || '—' }} · 超时 connect {{ config.connectTimeout }}s / first-token
          {{ config.firstTokenTimeout }}s / total {{ config.timeout }}s
        </p>
      </div>

      <div class="flex flex-wrap items-center gap-3">
        <button
          type="submit"
          :disabled="saving"
          class="rounded-md bg-emerald-500 px-4 py-2 text-sm font-medium text-white transition hover:bg-emerald-600 disabled:opacity-60"
        >
          {{ saving ? '保存中…' : '保存配置' }}
        </button>
        <button
          type="button"
          :disabled="testing"
          class="rounded-md border border-slate-300 px-4 py-2 text-sm text-slate-600 transition hover:bg-slate-100 disabled:opacity-60 dark:border-slate-600 dark:text-slate-300 dark:hover:bg-slate-700"
          @click="onTest"
        >
          {{ testing ? '自测中…' : '连通性自测' }}
        </button>
        <button
          type="button"
          class="rounded-md px-3 py-2 text-sm text-slate-500 transition hover:text-slate-700 dark:text-slate-400 dark:hover:text-slate-200"
          @click="load"
        >
          重新读取
        </button>
      </div>

      <div
        v-if="testResult"
        class="rounded-md border px-4 py-3 text-sm"
        :class="
          testResult.ok
            ? 'border-emerald-200 bg-emerald-50 text-emerald-700 dark:border-emerald-500/40 dark:bg-emerald-500/10 dark:text-emerald-300'
            : 'border-amber-200 bg-amber-50 text-amber-700 dark:border-amber-500/40 dark:bg-amber-500/10 dark:text-amber-300'
        "
      >
        {{ testResult.ok ? '连通性正常' : '连通性异常' }} · {{ testResult.message }} · model
        {{ testResult.model }} · 耗时 {{ testResult.elapsedMs }}ms
      </div>
    </form>
  </section>
</template>
