package com.example.techcommunity.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.techcommunity.entity.Project;
import org.apache.ibatis.annotations.Mapper;

/**
 * 项目 Mapper（继承 MyBatis Plus BaseMapper 获得 CRUD）。
 */
@Mapper
public interface ProjectMapper extends BaseMapper<Project> {
}
