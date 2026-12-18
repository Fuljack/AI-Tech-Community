package com.fuljack.community.ai.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import lombok.Data;

/**
 * 通用流式对话请求体（{@code POST /api/ai/stream}）。
 *
 * <p>与 {@link AiChatRequestDTO} 的区别：本接口是<b>无状态的模型输出直通通道</b>——
 * 不套「小小袁」人设 Prompt、不做 RAG 检索、零命中也不改写答案，
 * 由调用方（用户界面）自备 system 与对话历史，服务端只负责把模型增量逐帧推回去。</p>
 *
 * <p>两种传参方式，{@code messages} 优先：</p>
 * <ul>
 *   <li><b>messages</b>：完整对话数组，多轮上下文由调用方维护（推荐）；</li>
 *   <li><b>question</b>：单轮提问，服务端包成一条 user 消息（便捷用法）。</li>
 * </ul>
 */
@Data
@Schema(description = "通用流式对话请求（模型输出直通）")
public class AiStreamRequestDTO {

    @Schema(description = "会话 ID；缺省或格式非法时由服务端生成并通过首帧回传", example = "1f2e3d4c-5b6a-4789-9abc-def012345678")
    private String sessionId;

    @Schema(description = "单轮提问；与 messages 二选一，messages 优先", example = "你好，介绍一下你自己")
    private String question;

    @Schema(description = "完整对话消息列表，按时间顺序；role 仅支持 system / user / assistant")
    private List<Message> messages;

    @Schema(description = "是否注入站点资料（站点内 AI 面板用）。默认 false = 纯直通；"
            + "true 时用最近一条 user 提问做 RAG 检索，命中则以「小小袁」人设 + 资料作为 system，"
            + "并在正文后补一帧 references；零命中仍照常回答，不改成兜底话术",
            example = "false")
    private Boolean useProfileContext;

    /** 单条对话消息 */
    @Data
    @Schema(description = "对话消息")
    public static class Message {

        @Schema(description = "角色：system / user / assistant", example = "user")
        private String role;

        @Schema(description = "消息正文", example = "你好")
        private String content;
    }
}
