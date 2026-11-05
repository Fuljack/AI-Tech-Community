package com.example.techcommunity.llm;

import lombok.Builder;
import lombok.Data;

/**
 * LLM 流式调用结果（Task-D015）：
 * 既承载"成功 / 失败"状态，也承载日志所需的耗时、首 token 时延与 token 用量。
 *
 * <p>{@code available=false} 表示未启用 / 未配置 key —— 此时属于<b>正常降级</b>，
 * 上层直接输出兜底话术，不应向访客暴露任何错误。</p>
 */
@Data
@Builder
public class LLMStreamResult {

    /** 是否完整走完了上游流（中途被下游中断 / 超时则为 false） */
    private boolean success;

    /** 通道是否可用（未配置 key 时为 false） */
    private boolean available;

    /** 失败原因；成功时为 null */
    private LLMException.Reason failureReason;

    /** 上游 HTTP 状态码；未拿到响应时为 0 */
    private int httpStatus;

    /** 拼接后的完整回答（失败但已产出部分内容时仍保留，便于前端保留已输出内容） */
    private String content;

    /** 已输出字符数 */
    private int charCount;

    /** 总耗时（毫秒） */
    private long elapsedMillis;

    /** 首 token 时延（毫秒）；未产出内容时为 -1 */
    private long firstTokenMillis;

    /** 上游返回的 prompt token 用量；未返回时为 null */
    private Integer promptTokens;

    /** 上游返回的 completion token 用量；未返回时为 null */
    private Integer completionTokens;

    /** 是否发生过降级（未调用或调用失败） */
    public boolean degraded() {
        return !success;
    }
}
