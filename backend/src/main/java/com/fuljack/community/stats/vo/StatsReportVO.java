package com.fuljack.community.stats.vo;

import lombok.Data;

/**
 * 访问上报响应（POST /api/stats/pv）。
 * 返回上报后的当日累计 PV / UV，便于前端自测与调试。
 */
@Data
public class StatsReportVO {

    /** 统计日期 yyyy-MM-dd */
    private String date;

    /** 当日累计 PV */
    private long pv;

    /** 当日累计 UV */
    private long uv;
}
