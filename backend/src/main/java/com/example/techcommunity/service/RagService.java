package com.example.techcommunity.service;

import com.example.techcommunity.vo.RagContextVO;

import java.util.List;

/**
 * 简易 RAG 检索服务（Task-D017-1，对应 PROJECT_DESIGN.md § 六 6.3）。
 *
 * <p>职责边界：只做「关键词提取 → 三类路由 → LIKE 打分 → 预算裁剪 → 零命中判定」，
 * 不负责 SSE、限流、会话与 Prompt 拼装（那些属于 D017-2）。</p>
 *
 * <p>语料白名单：仅 {@code profile} / {@code project(status=1)} / {@code article(status=1)}，
 * <b>严禁</b>检索 {@code message}、{@code admin}、{@code ai_chat_log}（§ 6.9）。</p>
 */
public interface RagService {

    /**
     * 按访客问题检索资料并拼装上下文。
     *
     * @param question 访客原始问题（可为任意文本，内部做清洗）
     * @return 检索结果；{@link RagContextVO#isEmpty()} 为 true 表示零命中
     */
    RagContextVO retrieve(String question);

    /**
     * 关键词提取（独立暴露便于单测与排查）：去控制字符 → 去中英标点 → 去停用词 →
     * 保留长度 ≥ 2 的中文词 / 英文单词（小写）→ 最多 8 个。
     *
     * @param question 原始问题
     * @return 关键词列表（保持原顺序，可能为空列表）
     */
    List<String> extractKeywords(String question);
}
