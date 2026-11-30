package com.cableprocesssystem.utils;

/**
 * 字符串工具类 - 统一处理空值判断
 */
public class StringUtils {

    /**
     * 判断字符串是否为空或无效值
     * 无效值包括：null、空字符串、仅空白字符、"/"、"—"、"NULL"
     */
    public static boolean isNullOrEmpty(String value) {
        if (value == null) {
            return true;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() || "/".equals(trimmed) || "—".equals(trimmed) || "NULL".equalsIgnoreCase(trimmed);
    }

    /**
     * 判断字符串是否非空且有效
     */
    public static boolean isNotNullOrEmpty(String value) {
        return !isNullOrEmpty(value);
    }

    /**
     * 安全获取字符串（null转换为空字符串）
     */
    public static String safeValue(String value) {
        return value == null ? "" : value.trim();
    }

    /**
     * 提取第一个有效值（处理多值情况，如 "130 145 155"）
     */
    public static String extractFirstValue(String value) {
        if (isNullOrEmpty(value)) {
            return null;
        }
        String trimmed = value.trim();
        // 处理多个值的情况，取第一个
        if (trimmed.contains(" ")) {
            return trimmed.split("\\s+")[0];
        }
        return trimmed;
    }

    /**
     * 提取范围值的第一个值（处理 "10-20" 格式）
     */
    public static String extractFirstFromRange(String value) {
        if (isNullOrEmpty(value)) {
            return null;
        }
        String first = extractFirstValue(value);
        if (first != null && first.contains("-")) {
            return first.split("-")[0].trim();
        }
        return first;
    }
    /**
     * 判断字符串是否包含中文字符
     */
    public static boolean containsChinese(String value) {
        if (isNullOrEmpty(value)) {
            return false;
        }
        return value.matches(".*[\\u4e00-\\u9fa5].*");
    }

    /**
     * 去除字符串中的所有空白字符
     */
    public static String removeWhitespace(String value) {
        if (isNullOrEmpty(value)) {
            return value;
        }
        return value.replaceAll("\\s+", "");
    }
}