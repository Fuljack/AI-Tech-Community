package com.fuljack.community.message.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.fuljack.community.message.dto.MessageQuery;
import com.fuljack.community.message.dto.MessageSaveDTO;
import com.fuljack.community.message.vo.MessageVO;

/**
 * 留言 Service（Task-C010 / M9）。
 */
public interface MessageService {

    /**
     * 提交留言（前台公开）。
     * 同一 IP 60 秒内只能提交 1 条，超限抛 429 业务异常。
     *
     * @return 创建后的留言（含服务端生成的 createTime，前端乐观更新直接用它，避免时区偏差）
     */
    MessageVO createMessage(MessageSaveDTO dto, String ip);

    /** 前台留言列表：只返回 status=1 */
    IPage<MessageVO> listMessages(MessageQuery query);

    /** 管理端留言列表：全部留言，可按状态 / 关键字筛选 */
    IPage<MessageVO> adminList(MessageQuery query);

    /**
     * 切换留言显示状态。
     *
     * @param status 0隐藏 / 1显示
     */
    void updateStatus(Long id, Integer status);
}
