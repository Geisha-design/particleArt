package com.lotus.hazchemassistant.util;

import org.springframework.util.StringUtils;

import java.util.Arrays;
import java.util.stream.Collectors;

/**
 * 全文检索关键词处理：将用户输入转换为 MySQL FULLTEXT 布尔模式安全语法
 *
 * 处理要点：
 * - 去除布尔模式保留符号 (+ - > < ( ) ~ * " @) 防止语法注入/报错
 * - 多个词拆分后，每个词加 + 前缀和 * 后缀（要求包含 + 支持前缀匹配）
 *   例如 "报关 单证" -> "+报关* +单证*"
 */
public final class FullTextQueryHelper {

    private FullTextQueryHelper() {}

    private static final String RESERVED = "+-><()~*\"@";

    public static String toBooleanMode(String keyword) {
        if (!StringUtils.hasText(keyword)) {
            return null;
        }
        String cleaned = keyword;
        for (char c : RESERVED.toCharArray()) {
            cleaned = cleaned.replace(String.valueOf(c), " ");
        }
        String result = Arrays.stream(cleaned.trim().split("\\s+"))
                .filter(StringUtils::hasText)
                .map(token -> "+" + token + "*")
                .collect(Collectors.joining(" "));
        return StringUtils.hasText(result) ? result : null;
    }
}
