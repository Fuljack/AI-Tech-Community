package com.fuljack.community.stats.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 访问上报 DTO（POST /api/stats/pv）。
 * path 为前端路由路径，用于统计页面维度分布。
 */
@Data
public class StatsReportDTO {

    /** 页面路径，如 / 、/blog、/blog/vue3-composition-api */
    @NotBlank(message = "页面路径不能为空")
    @Size(max = 200, message = "页面路径最长 200 个字符")
    private String path;
}
