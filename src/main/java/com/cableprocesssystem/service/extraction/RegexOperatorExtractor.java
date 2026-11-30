package com.cableprocesssystem.service.extraction;

import org.springframework.stereotype.Component;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class RegexOperatorExtractor implements OperatorExtractor {

    // 支持多种模式：主机手/操机手/操作手，后跟中文姓名（2-4字）
    // 匹配 "主机手杜伟"、"主机手:施金林"、"主机手：唐清林" 等格式
    private static final Pattern[] PATTERNS = {
            // 格式：主机手杜伟（无分隔符）
            Pattern.compile("主机手([\\u4e00-\\u9fa5]{2,4})"),
            // 格式：主机手:施金林 或 主机手：唐清林
            Pattern.compile("主机手[：:]\\s*([\\u4e00-\\u9fa5]{2,4})"),
            // 格式：主机手 杜伟（空格分隔）
            Pattern.compile("主机手\\s+([\\u4e00-\\u9fa5]{2,4})"),
            // 格式：操机手:张三
            Pattern.compile("操机手[：:]\\s*([\\u4e00-\\u9fa5]{2,4})"),
            // 格式：操作手:李四
            Pattern.compile("操作手[：:]\\s*([\\u4e00-\\u9fa5]{2,4})"),
    };

    @Override
    public String extract(String remark) {
        if (remark == null || remark.trim().isEmpty()) {
            return null;
        }

        for (Pattern pattern : PATTERNS) {
            Matcher matcher = pattern.matcher(remark);
            if (matcher.find()) {
                String name = matcher.group(1);
                if (name != null && !name.isEmpty()) {
                    return name;
                }
            }
        }

        return null; // 未找到操机手信息
    }
}