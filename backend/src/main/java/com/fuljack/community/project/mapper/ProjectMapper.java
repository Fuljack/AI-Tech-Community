package com.fuljack.community.project.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fuljack.community.project.entity.Project;
import org.apache.ibatis.annotations.Mapper;

/**
 * 项目 Mapper（继承 MyBatis Plus BaseMapper 获得 CRUD）。
 */
@Mapper
public interface ProjectMapper extends BaseMapper<Project> {
}
