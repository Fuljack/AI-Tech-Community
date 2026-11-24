package com.fuljack.community.ai.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 系统运行期配置（Task-D018）：KV 表，当前承载 LLM 相关配置。
 *
 * <p>为什么单独建表而不写 application.yml：管理端注入属于运行期可变配置，
 * 写文件会导致「必须重启才生效」且污染仓库工作区（key 有被误提交的风险）。
 * 落库后由 {@code LlmConfigService} 加载并覆盖 {@code LlmProperties}，无需重启。</p>
 *
 * <p>敏感值（如 llm.api_key）在写库前经 {@code CryptoUtils} 加密，库里不存明文。</p>
 */
@Data
@TableName("sys_config")
public class SysConfig {

    /** 配置键，如 llm.api_key / llm.base_url */
    @TableId(value = "config_key", type = IdType.INPUT)
    private String configKey;

    /** 配置值（敏感项为 enc:v1: 前缀的密文） */
    private String configValue;

    /** 最后更新时间（MySQL DATETIME，Java 侧以 yyyy-MM-dd HH:mm:ss 字符串承载） */
    private String updatedAt;
}
