package com.fuljack.community.stats.controller;

import com.fuljack.community.common.Result;
import com.fuljack.community.infra.utils.IpUtils;
import com.fuljack.community.stats.dto.StatsReportDTO;
import com.fuljack.community.stats.service.StatsService;
import com.fuljack.community.stats.vo.StatsReportVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 访问统计 Controller（前台公开）。
 * 对齐 API_DOCUMENT.md § 5.4：POST /api/stats/pv
 */
@Tag(name = "Stats", description = "访问统计")
@RestController
@RequestMapping("/api/stats")
@RequiredArgsConstructor
public class StatsController {

    private final StatsService statsService;

    @PostMapping("/pv")
    @Operation(summary = "上报一次页面访问（PV +1 / UV 按 IP 去重）")
    public Result<StatsReportVO> report(@Valid @RequestBody StatsReportDTO dto,
                                        HttpServletRequest request) {
        String ip = IpUtils.getClientIp(request);
        return Result.ok(statsService.report(dto.getPath(), ip));
    }
}
