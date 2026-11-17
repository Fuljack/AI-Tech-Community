package com.fuljack.community.profile.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fuljack.community.profile.entity.Profile;
import org.apache.ibatis.annotations.Mapper;

/**
 * Profile Mapper。
 * profile 表只有一行数据（id=1），全部接口走 MyBatis Plus BaseMapper。
 */
@Mapper
public interface ProfileMapper extends BaseMapper<Profile> {
}
