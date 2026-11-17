package com.fuljack.community.stats.service;

import com.fuljack.community.stats.vo.StatsOverviewVO;
import com.fuljack.community.stats.vo.StatsReportVO;

/**
 * 访问统计 Service（Task-C011 / M10）。
 */
public interface StatsService {

    /**
     * 上报一次页面访问。
     *
     * @param path 页面路径
     * @param ip   访客 IP
     * @return 上报后的当日累计 PV / UV
     */
    StatsReportVO report(String path, String ip);

    /**
     * 管理端统计概览：当日 / 昨日 PV-UV、近 7 日趋势、当日页面分布。
     */
    StatsOverviewVO overview();
}
