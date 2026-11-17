package com.fuljack.community.infra.utils;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * 敏感配置加解密（Task-D018）：管理端注入的 LLM API Key 落库前必须加密。
 *
 * <p><b>算法</b>：AES-256 / GCM / NoPadding，随机 12 字节 IV，128 位认证标签。
 * 存储格式 {@code enc:v1:Base64(IV || 密文+tag)}，带前缀便于识别历史明文值并兼容升级。</p>
 *
 * <p><b>主密钥</b>：来自环境变量 {@code CONFIG_SECRET}；未配置时回落到 JWT secret 派生
 * （两者都在外部配置，不落源码）。主密钥变更会导致旧密文无法解密——此时按「未配置 key」处理，
 * 在管理页重新录入即可，不影响其它功能。</p>
 *
 * <p><b>边界</b>：本类只做「可逆加密以隔离明文落库」，不替代磁盘/数据库权限控制；
 * 明文一旦进入日志或对话即视为泄露。</p>
 */
public final class CryptoUtils {

    private static final String TRANSFORMATION = "AES/GCM/NoPadding";

    private static final String ALGORITHM = "AES";

    /** GCM 推荐 IV 长度 96 bit */
    private static final int IV_LENGTH = 12;

    /** 认证标签长度（bit） */
    private static final int TAG_BITS = 128;

    /** 密文前缀：带前缀的是本类加密的，不带的视为历史明文 */
    private static final String PREFIX = "enc:v1:";

    private static final SecureRandom RANDOM = new SecureRandom();

    private CryptoUtils() {
    }

    /** 由外部密钥字符串派生固定 256 位 AES 密钥（SHA-256 拉伸，避免长度不足） */
    public static SecretKey deriveKey(String secret) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(secret.getBytes(StandardCharsets.UTF_8));
            return new SecretKeySpec(digest, ALGORITHM);
        } catch (Exception e) {
            throw new IllegalStateException("派生配置密钥失败", e);
        }
    }

    /** 判断该值是否为本类加密后的密文 */
    public static boolean isEncrypted(String value) {
        return value != null && value.startsWith(PREFIX);
    }

    /** 加密；入参空白时原样返回（不产生无意义密文） */
    public static String encrypt(String plain, SecretKey key) {
        if (plain == null || plain.isBlank()) {
            return plain;
        }
        try {
            byte[] iv = new byte[IV_LENGTH];
            RANDOM.nextBytes(iv);
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, iv));
            byte[] cipherText = cipher.doFinal(plain.getBytes(StandardCharsets.UTF_8));

            byte[] packed = new byte[iv.length + cipherText.length];
            System.arraycopy(iv, 0, packed, 0, iv.length);
            System.arraycopy(cipherText, 0, packed, iv.length, cipherText.length);
            return PREFIX + Base64.getEncoder().encodeToString(packed);
        } catch (Exception e) {
            throw new IllegalStateException("配置加密失败", e);
        }
    }

    /**
     * 解密。非密文（历史明文 / 空值）原样返回；密文解不开时返回 null，
     * 由调用方按「key 不可用」降级，避免把异常抛到请求链路。
     */
    public static String decrypt(String stored, SecretKey key) {
        if (!isEncrypted(stored)) {
            return stored;
        }
        try {
            byte[] packed = Base64.getDecoder().decode(stored.substring(PREFIX.length()));
            if (packed.length <= IV_LENGTH) {
                return null;
            }
            byte[] iv = new byte[IV_LENGTH];
            byte[] cipherText = new byte[packed.length - IV_LENGTH];
            System.arraycopy(packed, 0, iv, 0, IV_LENGTH);
            System.arraycopy(packed, IV_LENGTH, cipherText, 0, cipherText.length);

            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, iv));
            return new String(cipher.doFinal(cipherText), StandardCharsets.UTF_8);
        } catch (Exception e) {
            return null;
        }
    }
}
