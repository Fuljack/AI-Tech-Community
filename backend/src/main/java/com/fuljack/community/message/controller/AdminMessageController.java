package com.fuljack.community.message.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.fuljack.community.common.Result;
import com.fuljack.community.message.dto.MessageQuery;
import com.fuljack.community.message.service.MessageService;
import com.fuljack.community.message.vo.MessageVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 留言 Admin Controller（受 AuthInterceptor 保护：/api/admin/**）。
 * 对齐 API_DOCUMENT.md § 5.3：GET /api/admin/messages、PUT /api/admin/messages/{id}/status
 */
@Tag(name = "Admin · Message", description = "管理端 · 留言管理")
@RestController
@RequestMapping("/api/admin/messages")
@RequiredArgsConstructor
public class AdminMessageController {

    private final MessageService messageService;

    @GetMapping
    @Operation(summary = "留言列表（管理端，全部状态）")
    public Result<IPage<MessageVO>> list(MessageQuery query) {
        return Result.ok(messageService.adminList(query));
    }

    @PutMapping("/{id}/status")
    @Operation(summary = "切换留言显示 / 隐藏状态")
    public Result<Void> updateStatus(@PathVariable Long id,
                                     @RequestParam Integer status) {
        messageService.updateStatus(id, status);
        return Result.ok(status == 1 ? "已显示" : "已隐藏", null);
    }
}
