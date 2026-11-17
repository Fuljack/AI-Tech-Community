import { describe, expect, it, vi } from 'vitest'
import { consumeStream, DONE_MARKER, handleFrame, parseSseChunk, takeFrame } from '@/features/ai/utils/sse'

/** 把若干字节块拼成一个流（模拟 fetch 响应体） */
function streamOf(chunks: Uint8Array[]): ReadableStream<Uint8Array> {
  return new ReadableStream<Uint8Array>({
    start(controller) {
      for (const chunk of chunks) controller.enqueue(chunk)
      controller.close()
    },
  })
}

/** 把整段 SSE 文本按固定字节长度切片，用于制造「半帧 / 半个中文字」的边界 */
function slicedFrames(text: string, bytesPerChunk: number): Uint8Array[] {
  const all = new TextEncoder().encode(text)
  const chunks: Uint8Array[] = []
  for (let i = 0; i < all.length; i += bytesPerChunk) {
    chunks.push(all.slice(i, i + bytesPerChunk))
  }
  return chunks
}

describe('takeFrame', () => {
  it('按空行切出第一帧并返回剩余缓冲', () => {
    const result = takeFrame('data: {"content":"你"}\n\ndata: {"content":"好"}\n\n')
    expect(result).not.toBeNull()
    expect(result?.frame).toBe('data: {"content":"你"}')
    expect(result?.rest).toBe('data: {"content":"好"}\n\n')
  })

  it('兼容 CRLF 分隔', () => {
    const result = takeFrame('data: {"content":"a"}\r\n\r\nrest')
    expect(result?.frame).toBe('data: {"content":"a"}')
    expect(result?.rest).toBe('rest')
  })

  it('没有空行时返回 null（半帧必须留在缓冲里）', () => {
    expect(takeFrame('data: {"content":"半')).toBeNull()
  })
})

describe('handleFrame', () => {
  it('解析 content 增量', () => {
    const onDelta = vi.fn()
    const done = handleFrame('data: {"content":"你好"}', { onDelta })
    expect(done).toBe(false)
    expect(onDelta).toHaveBeenCalledWith('你好')
  })

  it('首帧 sessionId 与 references 分别回调', () => {
    const onSessionId = vi.fn()
    const onReferences = vi.fn()
    handleFrame('data: {"sessionId":"0f8fad5b-d9cb-469f-a165-70867728950e"}', { onSessionId })
    handleFrame('data: {"references":[{"type":"article","title":"RAG 实践","url":"/articles/rag"}]}', {
      onReferences,
    })
    expect(onSessionId).toHaveBeenCalledWith('0f8fad5b-d9cb-469f-a165-70867728950e')
    expect(onReferences).toHaveBeenCalledWith([
      { type: 'article', title: 'RAG 实践', url: '/articles/rag' },
    ])
  })

  it('忽略心跳注释帧与 event/id 等非 data 字段', () => {
    const onDelta = vi.fn()
    expect(handleFrame(': ping', { onDelta })).toBe(false)
    expect(handleFrame('event: message\nid: 7', { onDelta })).toBe(false)
    expect(onDelta).not.toHaveBeenCalled()
  })

  it('单帧 JSON 解析失败只丢弃自己，不抛异常', () => {
    const onDelta = vi.fn()
    expect(() => handleFrame('data: {broken', { onDelta })).not.toThrow()
    expect(onDelta).not.toHaveBeenCalled()
  })

  it('[DONE] 触发 onDone 并返回 true', () => {
    const onDone = vi.fn()
    expect(handleFrame(`data: ${DONE_MARKER}`, { onDone })).toBe(true)
    expect(onDone).toHaveBeenCalledTimes(1)
  })

  it('多行 data 按 SSE 规范用换行拼接', () => {
    const onDelta = vi.fn()
    handleFrame('data: {"content":"第一行"}\ndata: {"content":"第二行"}', { onDelta })
    // 拼成一段非法 JSON → 静默忽略，不应误报半截内容
    expect(onDelta).not.toHaveBeenCalled()
  })
})

describe('parseSseChunk', () => {
  it('一次处理多个完整帧，把半帧留在 rest', () => {
    const deltas: string[] = []
    const result = parseSseChunk('data: {"content":"A"}\n\ndata: {"content":"B"}\n\ndata: {"cont', {
      onDelta: (text) => deltas.push(text),
    })
    expect(deltas).toEqual(['A', 'B'])
    expect(result.rest).toBe('data: {"cont')
    expect(result.done).toBe(false)
  })

  it('遇到 [DONE] 立即停止，其后的帧不再解析', () => {
    const deltas: string[] = []
    const onDone = vi.fn()
    const result = parseSseChunk(
      `data: {"content":"A"}\n\ndata: ${DONE_MARKER}\n\ndata: {"content":"不该出现"}\n\n`,
      { onDelta: (text) => deltas.push(text), onDone },
    )
    expect(result.done).toBe(true)
    expect(onDone).toHaveBeenCalledTimes(1)
    expect(deltas).toEqual(['A'])
  })
})

describe('consumeStream', () => {
  it('逐帧回调增量，遇 [DONE] 结束', async () => {
    const deltas: string[] = []
    const onDone = vi.fn()
    const onSessionId = vi.fn()
    await consumeStream(
      streamOf(
        slicedFrames(
          'data: {"sessionId":"0f8fad5b-d9cb-469f-a165-70867728950e"}\n\n' +
            'data: {"content":"你好"}\n\n' +
            'data: {"content":"，世界"}\n\n' +
            `data: ${DONE_MARKER}\n\n`,
          7,
        ),
      ),
      { onSessionId, onDelta: (text) => deltas.push(text), onDone },
    )
    expect(onSessionId).toHaveBeenCalledWith('0f8fad5b-d9cb-469f-a165-70867728950e')
    // 7 字节一切会把「你」「好」切在两个 chunk 上，这里能拼回来才算实现正确
    expect(deltas).toEqual(['你好', '，世界'])
    expect(onDone).toHaveBeenCalledTimes(1)
  })

  it('末尾缺少空行的最后一帧也要兜底处理', async () => {
    const deltas: string[] = []
    await consumeStream(streamOf(slicedFrames('data: {"content":"尾部"}', 5)), {
      onDelta: (text) => deltas.push(text),
    })
    expect(deltas).toEqual(['尾部'])
  })

  it('空流直接结束，不抛异常', async () => {
    const onDelta = vi.fn()
    await expect(consumeStream(streamOf([]), { onDelta })).resolves.toBeUndefined()
    expect(onDelta).not.toHaveBeenCalled()
  })
})
