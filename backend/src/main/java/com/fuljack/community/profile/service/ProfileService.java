package com.fuljack.community.profile.service;

import com.fuljack.community.profile.entity.Profile;
import com.fuljack.community.profile.vo.ProfileVO;

/**
 * 个人信息 Service 接口。
 */
public interface ProfileService {

    /**
     * 获取个人信息（只取一行 id=1）。
     *
     * @return ProfileVO
     * @throws com.fuljack.community.common.BusinessException 当未初始化时抛出 404
     */
    ProfileVO getProfile();

    /**
     * 保存个人头像（PUT /api/admin/profile/avatar）。
     *
     * @param avatar {@code /uploads/yyyy/MM/xxx.png} 相对路径、http(s) 外链，或空串表示清空
     * @return 更新后的个人信息
     */
    ProfileVO updateAvatar(String avatar);

    // TODO（Task-C009 遗留项 R1，本轮明确不补）：
    // API_DOCUMENT.md § 1.2 定义了 PUT /api/admin/profile，但本接口尚未实现，
    // 目前简历里的教育背景 / 工作经历只能直接改数据库。
    // 补齐时注意：Profile 实体的 focus / frontendStack / backendStack / aiStack /
    // education / experience 都是 JSON 字符串，保存时要序列化、读取时反序列化。
    // 详见 docs/FUNCTION_REQUIREMENTS.md → Task-C009 → 本任务遗留 R1。
}
