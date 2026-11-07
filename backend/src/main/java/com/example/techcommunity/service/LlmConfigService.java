package com.example.techcommunity.service;

import com.example.techcommunity.common.BusinessException;
import com.example.techcommunity.dto.LlmConfigSaveDTO;
import com.example.techcommunity.entity.SysConfig;
import com.example.techcommunity.llm.LLMClient;
import com.example.techcommunity.llm.LlmProperties;
import com.example.techcommunity.mapper.SysConfigMapper;
import com.example.techcommunity.utils.CryptoUtils;
import com.example.techcommunity.vo.LlmConfigVO;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * LLM 配置中心（Task-D018）：管理端注入的 key / base-url / model 落库并热生效。
 *
 * <p><b>优先级</b>：数据库（管理端）&gt; application.yml / 环境变量。每次保存后立即
 * 覆盖 {@link LlmProperties}，无需重启；{@link LLMClient} 在每次请求时读 properties，
 * 并对 base-url 变化自动重建端点。</p>
 *
 * <p><b>安全</b>：api_key 在库里只存密文（{@link CryptoUtils}），本类不回显明文、
 * 日志只输出 {@code sk-***}；yml 里不再需要 {@code LLM_API_KEY} 环境变量，
 * 但保留其作为兜底来源（优先级低于管理端）。</p>
 */
@Slf4j
@Service
public class LlmConfigService {

    /** 总开关 */
    public static final String KEY_ENABLED = "llm.enabled";

    /** API Key（密文存储） */
    public static final String KEY_API_KEY = "llm.api_key";

    /** OpenAI 兼容 base-url */
    public static final String KEY_BASE_URL = "llm.base_url";

    /** 模型名 */
    public static final String KEY_MODEL = "llm.model";

    /** 温度 */
    public static final String KEY_TEMPERATURE = "llm.temperature";

    /** 温度合法区间（对齐 OpenAI 兼容实现） */
    private static final double MIN_TEMPERATURE = 0D;

    private static final double MAX_TEMPERATURE = 2D;

    /** key 形态校验：可见 ASCII，8~200 位，避免把空白/中文误存成 key */
    private static final String KEY_FORMAT = "^[\\x21-\\x7E]{8,200}$";

    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final SysConfigMapper sysConfigMapper;

    private final LlmProperties properties;

    private final SecretKey secretKey;

    /** application.yml / 环境变量的原始快照：reload 时先回落再叠加数据库值，保证可清空可回退 */
    private final boolean ymlEnabled;

    private final String ymlApiKey;

    private final String ymlBaseUrl;

    private final String ymlModel;

    private final double ymlTemperature;

    /** key 来源：db / env / none */
    private volatile String apiKeySource = "none";

    /** 最后一次落库时间 */
    private volatile String updatedAt;

    public LlmConfigService(SysConfigMapper sysConfigMapper,
                            LlmProperties properties,
                            @Value("${config.secret:${jwt.secret:}}") String secret) {
        this.sysConfigMapper = sysConfigMapper;
        this.properties = properties;
        this.ymlEnabled = properties.isEnabled();
        this.ymlApiKey = properties.getApiKey();
        this.ymlBaseUrl = properties.getBaseUrl();
        this.ymlModel = properties.getModel();
        this.ymlTemperature = properties.getTemperature();
        this.secretKey = CryptoUtils.deriveKey(secret == null || secret.isBlank()
                ? "tech-community-config-fallback" : secret);
        if (secret == null || secret.isBlank()) {
            log.warn("未配置 config.secret / jwt.secret，配置加密使用内置兜底密钥（仅建议本地开发）");
        }
    }

    /** 启动时早于 Web 就绪加载一次，避免首屏请求仍按「未配置」走兜底 */
    @PostConstruct
    void init() {
        reload();
    }

    /** 容器就绪后再确认一次：此时 Spring SQL init 已执行完，sys_config 表必定存在 */
    @EventListener(ApplicationReadyEvent.class)
    public void onReady() {
        reload();
        if (properties.isEnabled() && properties.hasApiKey()) {
            log.info("管理端 LLM 配置已生效 source={} model={} baseUrl={}",
                    apiKeySource, properties.getModel(), properties.getBaseUrl());
        } else {
            log.warn("LLM 当前未启用（可在 /admin/settings 管理页注入 API Key）");
        }
    }

    /**
     * 从数据库重载并覆盖到 {@link LlmProperties}。
     * 读库失败时保持 yml 配置，不影响启动与其它功能。
     */
    public synchronized void reload() {
        Map<String, String> configs = new HashMap<>();
        String latest = null;
        try {
            List<SysConfig> list = sysConfigMapper.selectList(null);
            if (list != null) {
                for (SysConfig item : list) {
                    if (item == null || item.getConfigKey() == null) {
                        continue;
                    }
                    configs.put(item.getConfigKey(), item.getConfigValue());
                    if (item.getUpdatedAt() != null && (latest == null || item.getUpdatedAt().compareTo(latest) > 0)) {
                        latest = item.getUpdatedAt();
                    }
                }
            }
        } catch (Exception e) {
            log.warn("读取 sys_config 失败，继续沿用 application.yml 配置：{}", e.getMessage());
            applyFallback();
            return;
        }
        this.updatedAt = latest;

        // 1) 先回落 yml 快照
        applyFallback();

        // 2) 再按数据库值逐项覆盖（解析失败项忽略，保留 yml 值）
        String enabled = configs.get(KEY_ENABLED);
        if (enabled != null && !enabled.isBlank()) {
            properties.setEnabled(Boolean.parseBoolean(enabled.trim()));
        }

        String dbKey = CryptoUtils.decrypt(configs.get(KEY_API_KEY), secretKey);
        if (dbKey != null && !dbKey.isBlank()) {
            properties.setApiKey(dbKey.trim());
            apiKeySource = "db";
        } else if (configs.containsKey(KEY_API_KEY) && configs.get(KEY_API_KEY) != null
                && !configs.get(KEY_API_KEY).isBlank()) {
            log.warn("sys_config 中的 llm.api_key 无法解密（主密钥已变更？），按未配置处理，请在管理页重新录入");
        }

        String baseUrl = configs.get(KEY_BASE_URL);
        if (baseUrl != null && !baseUrl.isBlank()) {
            properties.setBaseUrl(baseUrl.trim());
        }

        String model = configs.get(KEY_MODEL);
        if (model != null && !model.isBlank()) {
            properties.setModel(model.trim());
        }

        String temperature = configs.get(KEY_TEMPERATURE);
        if (temperature != null && !temperature.isBlank()) {
            try {
                double parsed = Double.parseDouble(temperature.trim());
                if (parsed >= MIN_TEMPERATURE && parsed <= MAX_TEMPERATURE) {
                    properties.setTemperature(parsed);
                }
            } catch (NumberFormatException ignored) {
                log.warn("llm.temperature 配置非法，沿用默认值 {}", ymlTemperature);
            }
        }
    }

    /**
     * 保存配置：空 key 表示「不修改」，{@code clearApiKey=true} 表示清空；
     * 保存成功后立即 reload 生效。
     */
    public synchronized LlmConfigVO save(LlmConfigSaveDTO dto) {
        if (dto == null) {
            throw new BusinessException("配置不能为空");
        }
        if (dto.getTemperature() != null
                && (dto.getTemperature() < MIN_TEMPERATURE || dto.getTemperature() > MAX_TEMPERATURE)) {
            throw new BusinessException("temperature 必须在 0~2 之间");
        }
        if (dto.getBaseUrl() != null && !dto.getBaseUrl().isBlank()
                && !dto.getBaseUrl().trim().matches("^https?://\\S+$")) {
            throw new BusinessException("base-url 必须是 http(s) 地址");
        }

        if (dto.getEnabled() != null) {
            upsert(KEY_ENABLED, String.valueOf(dto.getEnabled()));
        }
        if (dto.getBaseUrl() != null && !dto.getBaseUrl().isBlank()) {
            upsert(KEY_BASE_URL, dto.getBaseUrl().trim());
        }
        if (dto.getModel() != null && !dto.getModel().isBlank()) {
            upsert(KEY_MODEL, dto.getModel().trim());
        }
        if (dto.getTemperature() != null) {
            upsert(KEY_TEMPERATURE, String.valueOf(dto.getTemperature()));
        }
        if (Boolean.TRUE.equals(dto.getClearApiKey())) {
            remove(KEY_API_KEY);
            log.info("管理端已清空 LLM API Key");
        } else if (dto.getApiKey() != null && !dto.getApiKey().isBlank()) {
            String raw = dto.getApiKey().trim();
            if (!raw.matches(KEY_FORMAT)) {
                throw new BusinessException("API Key 格式不合法（应为 8~200 位可见字符）");
            }
            upsert(KEY_API_KEY, CryptoUtils.encrypt(raw, secretKey));
        }

        reload();
        log.info("LLM 配置已保存 source={} enabled={} model={} key={}",
                apiKeySource, properties.isEnabled(), properties.getModel(),
                LLMClient.maskKey(properties.getApiKey()));
        return current();
    }

    /** 当前生效配置（key 脱敏） */
    public LlmConfigVO current() {
        LlmConfigVO vo = new LlmConfigVO();
        vo.setEnabled(properties.isEnabled());
        String apiKey = properties.getApiKey();
        boolean configured = apiKey != null && !apiKey.isBlank();
        vo.setApiKeyConfigured(configured);
        vo.setApiKeyMasked(configured ? LLMClient.maskKey(apiKey) : "");
        vo.setApiKeySource(configured ? resolveSource() : "none");
        vo.setBaseUrl(properties.getBaseUrl());
        vo.setModel(properties.getModel());
        vo.setTemperature(properties.getTemperature());
        vo.setConnectTimeout(properties.getConnectTimeout());
        vo.setFirstTokenTimeout(properties.getFirstTokenTimeout());
        vo.setTimeout(properties.getTimeout());
        vo.setUpdatedAt(updatedAt);
        vo.setAvailable(properties.isEnabled() && configured);
        return vo;
    }

    /** 当前 key 是否来自数据库（管理端注入） */
    private String resolveSource() {
        if ("db".equals(apiKeySource)) {
            return "db";
        }
        return ymlApiKey != null && !ymlApiKey.isBlank() ? "env" : "none";
    }

    private void applyFallback() {
        properties.setEnabled(ymlEnabled);
        properties.setApiKey(ymlApiKey);
        properties.setBaseUrl(ymlBaseUrl);
        properties.setModel(ymlModel);
        properties.setTemperature(ymlTemperature);
        apiKeySource = (ymlApiKey != null && !ymlApiKey.isBlank()) ? "env" : "none";
    }

    private void upsert(String key, String value) {
        String now = LocalDateTime.now().format(TIME_FORMAT);
        SysConfig existing = sysConfigMapper.selectById(key);
        if (existing == null) {
            SysConfig entity = new SysConfig();
            entity.setConfigKey(key);
            entity.setConfigValue(value);
            entity.setUpdatedAt(now);
            sysConfigMapper.insert(entity);
        } else {
            existing.setConfigValue(value);
            existing.setUpdatedAt(now);
            sysConfigMapper.updateById(existing);
        }
        this.updatedAt = now;
    }

    private void remove(String key) {
        sysConfigMapper.deleteById(key);
        this.updatedAt = LocalDateTime.now().format(TIME_FORMAT);
    }
}
