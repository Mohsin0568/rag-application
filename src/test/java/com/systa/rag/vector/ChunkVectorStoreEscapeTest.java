package com.systa.rag.vector;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ChunkVectorStoreEscapeTest {

    @Test
    void escapesPunctuationButKeepsLettersDigitsAndUnderscore() {
        assertEquals("PDF\\#HR_Leave_Policy\\.pdf", ChunkVectorStoreService.escapeTag("PDF#HR_Leave_Policy.pdf"));
        assertEquals("DB\\#faqs", ChunkVectorStoreService.escapeTag("DB#faqs"));
    }

    @Test
    void escapesQueryOperators() {
        assertEquals("a\\|b\\}\\{\\-\\*", ChunkVectorStoreService.escapeTag("a|b}{-*"));
    }

    @Test
    void leavesNonAsciiCharactersUnescaped() {
        // a backslash before an emoji or em dash breaks the RediSearch match
        assertEquals("a😀b—c", ChunkVectorStoreService.escapeTag("a😀b—c"));
    }
}
