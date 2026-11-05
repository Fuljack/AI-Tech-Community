package com.example.techcommunity.vo;

import lombok.Data;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * RAG 检索结果（Task-D017-1 输出契约，供 D017-2 拼 Prompt 使用）。
 *
 * <p>上层（{@code AiChatController}）判定逻辑：{@link #isEmpty()} 为 true 时
 * <b>不调用 LLM</b>，直接流式返回 § 6.3.4 的固定话术；否则把 {@link #getContext()}
 * 填入 {@code PromptTemplates.CONTEXT_PLACEHOLDER}。</p>
 */
@Data
public class RagContextVO implements Serializable {

    /** 零命中标志：true 表示三类检索全空，上层不得调用 LLM */
    private boolean empty;

    /** 拼装后的资料正文（已剥离 HTML / Markdown，≤ 2500 字） */
    private String context = "";

    /** 实际拼入上下文的字符数（不含历史与提示词） */
    private int contextLength;

    /** 提取出的关键词（≤ 8 个，英文已小写） */
    private List<String> keywords = new ArrayList<>();

    /** 有检索结果的来源，可选值 profile / project / article（按拼装顺序） */
    private List<String> routes = new ArrayList<>();

    /** 引用来源，按拼装顺序（profile → project → article） */
    private List<RagReferenceVO> references = new ArrayList<>();
}
