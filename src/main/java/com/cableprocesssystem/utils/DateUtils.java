package com.cableprocesssystem.utils;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Arrays;
import java.util.List;

/**
 * 日期工具类 - 统一处理所有日期格式转换
 * 消除以下类中的重复日期解析代码：
 */
@Slf4j
@Component
public class DateUtils {

    // 支持的日期时间格式列表
    private static final List<DateTimeFormatter> DATE_TIME_FORMATTERS = Arrays.asList(
            DateTimeFormatter.ofPattern("yyyy-M-d H:mm"),
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"),
            DateTimeFormatter.ofPattern("yyyy/M/d H:mm"),
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSSSSS"),
            DateTimeFormatter.ofPattern("yyyy/MM/dd HH:mm:ss")
    );

    // 支持的日期格式列表
    private static final List<DateTimeFormatter> DATE_FORMATTERS = Arrays.asList(
            DateTimeFormatter.ofPattern("yyyy-MM-dd"),
            DateTimeFormatter.ofPattern("yyyy/M/d"),
            DateTimeFormatter.ofPattern("yyyy-M-d")
    );

    /**
     * 解析日期时间字符串
     * 支持多种格式：yyyy-M-d H:mm, yyyy-MM-dd HH:mm:ss, yyyy/M/d H:mm 等
     */
    public static LocalDateTime parseDateTime(String dateStr) {
        if (dateStr == null || dateStr.trim().isEmpty()) {
            return LocalDateTime.now();
        }

        // 过滤掉非日期字符串（如三位数字的项目编号）
        if (dateStr.matches("\\d{3}")) {
            log.debug("跳过非日期字符串: {}", dateStr);
            return LocalDateTime.now();
        }

        // 去除毫秒部分
        String cleaned = dateStr.split("\\.")[0];

        for (DateTimeFormatter formatter : DATE_TIME_FORMATTERS) {
            try {
                return LocalDateTime.parse(cleaned, formatter);
            } catch (DateTimeParseException ignored) {
            }
        }

        log.warn("日期解析失败: {}, 使用当前时间", dateStr);
        return LocalDateTime.now();
    }

    /**
     * 解析Excel日期（Excel序列号或字符串格式）
     */
    public static LocalDateTime parseExcelDate(String excelDate) {
        if (excelDate == null || excelDate.trim().isEmpty()) {
            return LocalDateTime.now();
        }
        String trimmed = excelDate.trim();

        // 尝试解析为 Excel 序列号
        try {
            double serialNumber = Double.parseDouble(trimmed);

            // Excel 日期序列号转换
            // Excel 以 1900-01-01 为第1天
            long days = (long) serialNumber;
            double fraction = serialNumber - days;

            LocalDateTime base = LocalDateTime.of(1900, 1, 1, 0, 0);
            LocalDateTime result = base.plusDays(days - 2);  // 减2因为 Excel 的 bug

            // 添加时间部分
            long seconds = (long) (fraction * 24 * 60 * 60);
            result = result.plusSeconds(seconds);

            log.debug("Excel序列号解析成功: '{}' -> {}", excelDate, result);
            return result;

        } catch (NumberFormatException e) {
            // 不是数字，尝试字符串格式解析
            return parseDateTime(excelDate);
        }
    }

    /**
     * 解析日期字符串为LocalDate
     */
    public static LocalDate parseDate(String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }

        String trimmed = value.trim();

        // 处理包含时间的字符串，只取日期部分
        if (trimmed.contains(" ")) {
            trimmed = trimmed.split(" ")[0];
        }

        // 尝试多种日期格式
        for (DateTimeFormatter formatter : DATE_FORMATTERS) {
            try {
                return LocalDate.parse(trimmed, formatter);
            } catch (DateTimeParseException ignored) {
            }
        }

        // 尝试解析Excel序列号
        try {
            double serial = Double.parseDouble(trimmed);
            return LocalDate.of(1900, 1, 1).plusDays((long) serial - 2);
        } catch (NumberFormatException e) {
            log.warn("日期解析失败: {}", value);
            return null;
        }
    }
    /**
     * 格式化 LocalDateTime 为标准字符串
     */
    public static String formatDateTime(LocalDateTime dateTime) {
        if (dateTime == null) {
            return "";
        }
        return dateTime.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
    }

    /**
     * 格式化 LocalDate 为标准字符串
     */
    public static String formatDate(LocalDate date) {
        if (date == null) {
            return "";
        }
        return date.format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
    }

    /**
     * 判断字符串是否为有效的日期
     */
    public static boolean isValidDate(String dateStr) {
        return parseDate(dateStr) != null;
    }

    /**
     * 判断字符串是否为有效的日期时间
     */
    public static boolean isValidDateTime(String dateTimeStr) {
        if (dateTimeStr == null || dateTimeStr.trim().isEmpty()) {
            return false;
        }
        String cleaned = dateTimeStr.split("\\.")[0];
        for (DateTimeFormatter formatter : DATE_TIME_FORMATTERS) {
            try {
                LocalDateTime.parse(cleaned, formatter);
                return true;
            } catch (DateTimeParseException ignored) {
            }
        }
        return false;
    }
}