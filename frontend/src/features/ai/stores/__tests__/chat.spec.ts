import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { createPinia, setActivePinia } from 'pinia'
import { useChatStore } from '@/features/ai/stores/chat'

const STORAGE_KEY = 'ai_chat_state_v1'
const SESSION_ID_PATTERN = /^[0-9a-fA-F-]{16,64}$/

function readPersisted(): { sessionId?: string; messages?: Array<{ status?: string }> } | null {
  const raw = sessionStorage.getItem(STORAGE_KEY)
  return raw ? JSON.parse(raw) : null
}

describe('chat store', () => {
  beforeEach(() => {
    sessionStorage.clear()
    setActivePinia(createPinia())
  })

  afterEach(() => {
    vi.useRealTimers()
  })

  describe('sessionId', () => {
    it('首次进入生成合法 sessionId 且消息为空', () => {
      const chat = useChatStore()
      expect(chat.sessionId).toMatch(SESSION_ID_PATTERN)
      expect(chat.messages).toEqual([])
      expect(chat.hasMessages).toBe(false)
    })

    it('从 sessionStorage 恢复已有 sessionId', () => {
      const saved = '0f8fad5b-d9cb-469f-a165-70867728950e'
      sessionStorage.setItem(STORAGE_KEY, JSON.stringify({ sessionId: saved, messages: [] }))
      const chat = useChatStore()
      expect(chat.sessionId).toBe(saved)
    })

    it('非法 sessionId 被丢弃并换成新值（对齐后端 SESSION_ID_PATTERN）', () => {
      sessionStorage.setItem(STORAGE_KEY, JSON.stringify({ sessionId: 'bad-id', messages: [] }))
      const chat = useChatStore()
      expect(chat.sessionId).not.toBe('bad-id')
      expect(chat.sessionId).toMatch(SESSION_ID_PATTERN)
    })

    it('setSessionId 覆盖非法值改为忽略，合法值生效并立即落盘', () => {
      const chat = useChatStore()
      const original = chat.sessionId

      chat.setSessionId('not-a-real-id')
      expect(chat.sessionId).toBe(original)

      const next = '5f2c1d3e-1111-4222-8333-444455556666'
      chat.setSessionId(`  ${next}  `)
      expect(chat.sessionId).toBe(next)
      expect(readPersisted()?.sessionId).toBe(next)
    })
  })

  describe('streaming 与 abort', () => {
    it('appendContent 把 pending 转为 streaming 并累加内容', () => {
      const chat = useChatStore()
      const message = chat.addMessage({ role: 'assistant', content: '', status: 'pending' })
      expect(message.status).toBe('pending')

      chat.appendContent(message.id, '你好')
      expect(message.content).toBe('你好')
      expect(message.status).toBe('streaming')

      chat.appendContent(message.id, '，世界')
      expect(message.content).toBe('你好，世界')
    })

    it('空增量不产生副作用，未知 id 静默忽略', () => {
      const chat = useChatStore()
      const message = chat.addMessage({ role: 'assistant', content: '保持', status: 'pending' })

      chat.appendContent(message.id, '')
      expect(message.content).toBe('保持')
      expect(message.status).toBe('pending')

      expect(() => chat.appendContent('missing-id', 'x')).not.toThrow()
    })

    it('abort 后把消息置为 stopped 并落盘（刷新不再转圈）', () => {
      const chat = useChatStore()
      const message = chat.addMessage({ role: 'assistant', content: '半句', status: 'streaming' })

      chat.patchMessage(message.id, { status: 'stopped' })
      expect(message.status).toBe('stopped')

      // patchMessage 走 150ms 节流，显式 flush 后校验落盘结果
      chat.persist()
      expect(readPersisted()?.messages?.[0]?.status).toBe('stopped')
    })

    it('流式期间落盘被节流：150ms 内不写，到点才写', () => {
      vi.useFakeTimers()
      const chat = useChatStore()
      const message = chat.addMessage({ role: 'assistant', content: '', status: 'pending' })
      chat.persist()
      const baseline = sessionStorage.getItem(STORAGE_KEY)

      chat.appendContent(message.id, '慢慢来')
      expect(sessionStorage.getItem(STORAGE_KEY)).toBe(baseline)

      vi.advanceTimersByTime(150)
      expect(sessionStorage.getItem(STORAGE_KEY)).not.toBe(baseline)
      expect(sessionStorage.getItem(STORAGE_KEY)).toContain('慢慢来')
    })

    it('刷新恢复时把 pending / streaming 归一为 stopped', () => {
      sessionStorage.setItem(
        STORAGE_KEY,
        JSON.stringify({
          sessionId: '0f8fad5b-d9cb-469f-a165-70867728950e',
          messages: [
            { id: 'm1', role: 'assistant', content: '半句', status: 'streaming', createdAt: 1 },
            { id: 'm2', role: 'user', content: '问题', status: 'done', createdAt: 2 },
            { id: 'm3', role: 'system', content: '脏数据', status: 'done', createdAt: 3 },
          ],
        }),
      )
      const chat = useChatStore()
      expect(chat.messages.map((item) => item.id)).toEqual(['m1', 'm2'])
      expect(chat.messages[0].status).toBe('stopped')
      expect(chat.hasMessages).toBe(true)
    })
  })

  describe('reset', () => {
    it('清空消息并换新 sessionId，立即落盘', () => {
      const chat = useChatStore()
      chat.addMessage({ role: 'user', content: '问题', status: 'done' })
      const before = chat.sessionId

      chat.reset()

      expect(chat.messages).toEqual([])
      expect(chat.hasMessages).toBe(false)
      expect(chat.sessionId).not.toBe(before)
      expect(chat.sessionId).toMatch(SESSION_ID_PATTERN)
      expect(readPersisted()?.sessionId).toBe(chat.sessionId)
    })
  })
})
