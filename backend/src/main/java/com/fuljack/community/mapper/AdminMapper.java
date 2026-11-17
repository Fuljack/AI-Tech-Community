package com.fuljack.community.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fuljack.community.entity.Admin;
import org.apache.ibatis.annotations.Mapper;

/**
 * 管理端账号 Mapper（MyBatis Plus BaseMapper 提供 CRUD）
 */
@Mapper
public interface AdminMapper extends BaseMapper<Admin> {
}
