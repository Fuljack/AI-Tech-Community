package com.example.techcommunity.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.techcommunity.entity.Admin;
import org.apache.ibatis.annotations.Mapper;

/**
 * 管理端账号 Mapper（MyBatis Plus BaseMapper 提供 CRUD）
 */
@Mapper
public interface AdminMapper extends BaseMapper<Admin> {
}
