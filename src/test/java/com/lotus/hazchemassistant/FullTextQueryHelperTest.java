package com.lotus.hazchemassistant;

import com.lotus.hazchemassistant.util.FullTextQueryHelper;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * 全文检索关键词转换单元测试
 */
class FullTextQueryHelperTest {

    @Test
    void blankReturnsNull() {
        assertNull(FullTextQueryHelper.toBooleanMode(null));
        assertNull(FullTextQueryHelper.toBooleanMode("   "));
    }

    @Test
    void singleWordGetsPrefixAndWildcard() {
        assertEquals("+报关*", FullTextQueryHelper.toBooleanMode("报关"));
    }

    @Test
    void multipleWords() {
        assertEquals("+报关* +单证*", FullTextQueryHelper.toBooleanMode("报关 单证"));
    }

    @Test
    void reservedCharsAreStripped() {
        // +、-、" 等保留符号应被清理，避免布尔模式语法错误
        assertEquals("+报关* +单证*", FullTextQueryHelper.toBooleanMode("+报关 -单证\""));
    }
}
