package com.lotus.hazchemassistant.util;

import org.springframework.util.StringUtils;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class HazardousChemicalNameHelper {

    private static final Pattern QUALIFIED_NAME_PATTERN = Pattern.compile(
            "^\\s*(.+?)\\s*[\\[［【]\\s*(.+?)\\s*[\\]］】]\\s*$"
    );

    private HazardousChemicalNameHelper() {
    }

    public static String toDisplayName(String chemicalName) {
        if (!StringUtils.hasText(chemicalName)) {
            return chemicalName;
        }

        String trimmedName = chemicalName.trim();
        Matcher matcher = QUALIFIED_NAME_PATTERN.matcher(trimmedName);
        if (!matcher.matches()) {
            return trimmedName;
        }

        String baseName = matcher.group(1).trim();
        String qualifier = matcher.group(2).trim();
        if (!StringUtils.hasText(baseName) || !StringUtils.hasText(qualifier)) {
            return trimmedName;
        }

        String connector = qualifier.endsWith("的") ? "" : "的";
        return qualifier + connector + baseName;
    }
}
