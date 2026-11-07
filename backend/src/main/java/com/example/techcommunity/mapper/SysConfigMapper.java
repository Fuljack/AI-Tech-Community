package com.example.techcommunity.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.techcommunity.entity.SysConfig;
import org.apache.ibatis.annotations.Mapper;

/** 系统配置 KV 表 Mapper（Task-D018） */
@Mapper
public interface SysConfigMapper extends BaseMapper<SysConfig> {
}
