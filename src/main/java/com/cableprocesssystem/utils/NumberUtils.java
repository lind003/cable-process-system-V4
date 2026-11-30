package com.cableprocesssystem.utils;

import lombok.extern.slf4j.Slf4j;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * 数值工具类 - 统一处理数值解析
 * 消除以下类中的重复数值解析代码：
 */
@Slf4j
public class NumberUtils {

    /**
     * 解析字符串为BigDecimal
     */
    public static BigDecimal parseBigDecimal(String value) {
        if (StringUtils.isNullOrEmpty(value)) {
            return null;
        }

        try {
            String firstValue = StringUtils.extractFirstFromRange(value);
            if (firstValue == null) {
                return null;
            }
            return new BigDecimal(firstValue);
        } catch (NumberFormatException e) {
            log.debug("数值解析失败: {}", value);
            return null;
        }
    }

    /**
     * 解析字符串为Double
     */
    public static Double parseDouble(String value) {
        BigDecimal bd = parseBigDecimal(value);
        return bd != null ? bd.doubleValue() : null;
    }

    /**
     * 解析字符串为Integer
     */
    public static Integer parseInteger(String value) {
        BigDecimal bd = parseBigDecimal(value);
        return bd != null ? bd.intValue() : null;
    }

    /**
     * 判断字符串是否为有效数字
     */
    public static boolean isNumeric(String value) {
        if (StringUtils.isNullOrEmpty(value)) {
            return false;
        }
        try {
            new BigDecimal(StringUtils.extractFirstFromRange(value));
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }
    /**
     * 判断字符串是否为整数
     */
    public static boolean isInteger(String value) {
        if (!isNumeric(value)) {
            return false;
        }
        try {
            String extracted = StringUtils.extractFirstFromRange(value);
            Integer.parseInt(extracted);
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    /**
     * BigDecimal 四舍五入
     */
    public static BigDecimal round(BigDecimal value, int scale) {
        if (value == null) {
            return null;
        }
        return value.setScale(scale, RoundingMode.HALF_UP);
    }

    /**
     * 安全比较两个 BigDecimal
     */
    public static int compare(BigDecimal v1, BigDecimal v2) {
        if (v1 == null && v2 == null) return 0;
        if (v1 == null) return -1;
        if (v2 == null) return 1;
        return v1.compareTo(v2);
    }

    /**
     * 检查数值是否在范围内
     */
    public static boolean isInRange(BigDecimal value, BigDecimal min, BigDecimal max) {
        if (value == null) {
            return false;
        }
        return (min == null || value.compareTo(min) >= 0)
                && (max == null || value.compareTo(max) <= 0);
    }
}