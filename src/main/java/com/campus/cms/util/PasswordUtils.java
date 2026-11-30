package com.campus.cms.util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;

/**
 * 密码工具（公共模块）：SHA-256 加盐哈希。
 *
 * <p><b>为什么不能明文存密码</b>：数据库一旦泄露（备份、SQL 注入、运维误操作），
 * 明文密码会直接暴露，而且用户往往在多个站点复用同一密码。
 *
 * <p><b>为什么必须加盐</b>：只做 SHA-256 不加盐，相同密码的哈希值也相同，
 * 攻击者可以用彩虹表批量反查。每个用户一个随机盐，使同样的密码产生完全不同的哈希。
 *
 * <p>存储格式：{@code sys_user} 表同时存 {@code password}（哈希）和 {@code salt}（盐）。
 * 校验时用同样的盐重新计算，再比对哈希，而不是还原原始密码。
 */
public final class PasswordUtils {

    private static final String ALGORITHM = "SHA-256";
    private static final int SALT_HEX_LENGTH = 16;
    private static final SecureRandom RANDOM = new SecureRandom();

    private PasswordUtils() {
    }

    /**
     * 生成 16 位十六进制随机盐。
     */
    public static String generateSalt() {
        byte[] bytes = new byte[SALT_HEX_LENGTH / 2];
        RANDOM.nextBytes(bytes);
        return toHex(bytes);
    }

    /**
     * 计算哈希：{@code SHA-256(salt + rawPassword)}。
     *
     * @param rawPassword 用户输入的明文密码
     * @param salt        该用户的盐
     * @return 64 位小写十六进制字符串
     */
    public static String encrypt(String rawPassword, String salt) {
        if (rawPassword == null) {
            throw new IllegalArgumentException("密码不能为 null");
        }
        String actualSalt = salt == null ? "" : salt;
        return sha256Hex(actualSalt + rawPassword);
    }

    /**
     * 校验密码是否匹配。
     *
     * <p>用 {@link MessageDigest#isEqual} 做定长时间比较，
     * 避免按字节提前返回造成的时序侧信道（原理与字符串比较的区别：
     * 普通 equals 发现第一个不同字节就返回，攻击者可据此逐字节猜出哈希）。
     */
    public static boolean matches(String rawPassword, String salt, String storedHash) {
        if (rawPassword == null || storedHash == null) {
            return false;
        }
        String computed = encrypt(rawPassword, salt);
        return MessageDigest.isEqual(
                computed.getBytes(StandardCharsets.UTF_8),
                storedHash.getBytes(StandardCharsets.UTF_8));
    }

    private static String sha256Hex(String text) {
        try {
            MessageDigest digest = MessageDigest.getInstance(ALGORITHM);
            return toHex(digest.digest(text.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            // JDK 保证 SHA-256 一定存在，走到这里说明运行环境异常
            throw new IllegalStateException("当前 JDK 不支持 SHA-256", e);
        }
    }

    private static String toHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) {
            sb.append(Character.forDigit((b >> 4) & 0xF, 16));
            sb.append(Character.forDigit(b & 0xF, 16));
        }
        return sb.toString();
    }
}
