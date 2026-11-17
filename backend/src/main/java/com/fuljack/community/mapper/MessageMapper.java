package com.fuljack.community.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fuljack.community.entity.Message;
import org.apache.ibatis.annotations.Mapper;

/**
 * 留言 Mapper（MyBatis Plus BaseMapper，无需 XML）。
 */
@Mapper
public interface MessageMapper extends BaseMapper<Message> {
}
