package com.fuljack.community.message.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.fuljack.community.common.Result;
import com.fuljack.community.infra.utils.IpUtils;
import com.fuljack.community.message.dto.MessageQuery;
import com.fuljack.community.message.dto.MessageSaveDTO;
import com.fuljack.community.message.service.MessageService;
import com.fuljack.community.message.vo.MessageVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 留言 Controller（前台公开）。
 * 对齐 API_DOCUMENT.md § 5：POST /api/messages、GET /api/messages
 */
@Tag(name = "Message", description = "留言板")
@RestController
@RequestMapping("/api/messages")
@RequiredArgsConstructor
public class MessageController {

    private final MessageService messageService;

    @PostMapping
    @Operation(summary = "提交留言（同一 IP 60 秒 1 条）")
    public Result<MessageVO> create(@Valid @RequestBody MessageSaveDTO dto,
                                    HttpServletRequest request) {
        String ip = IpUtils.getClientIp(request);
        return Result.ok("留言成功", messageService.createMessage(dto, ip));
    }

    @GetMapping
    @Operation(summary = "留言列表（仅显示已通过的）")
    public Result<IPage<MessageVO>> list(MessageQuery query) {
        return Result.ok(messageService.listMessages(query));
    }
}
