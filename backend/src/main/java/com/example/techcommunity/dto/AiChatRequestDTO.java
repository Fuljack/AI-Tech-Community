package com.example.techcommunity.dto;

import lombok.Data;

/**
 * AI 助手提问请求体（Task-D017-2，对应 API_DOCUMENT § 四 4.1）。
 *
 * <p>校验说明：本接口的失败返回要求「HTTP 200 + JSON 业务码」，且客户端通常带
 * {@code Accept: text/event-stream}，因此<b>不使用 {@code @Valid} 自动校验</b>
 * （校验异常经 {@code GlobalExceptionHandler} 返回 JSON 时会走内容协商，可能变成 406）。
 * 参数校验统一在 {@code AiChatController} 内手工完成，由控制器直接向
 * {@code HttpServletResponse} 写 JSON，彻底绕开内容协商（§6.6）。</p>
 */
@Data
public class AiChatRequestDTO {

    /** 访客问题：去控制字符与空白后 1~200 字（§6.7 L4） */
    private String question;

    /** 匿名会话 ID（可选）：正则 {@code ^[0-9a-fA-F-]{16,64}$}，缺失 / 非法时服务端重新生成并首帧回传（§6.5） */
    private String sessionId;
}
