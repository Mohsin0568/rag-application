package com.systa.rag.lifecycle;

import com.systa.rag.lifecycle.model.KnowledgeRequest;
import com.systa.rag.lifecycle.model.SourceType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class KnowledgeIdentityTest {

    @Test
    void buildsIdentityPerSourceType() {
        assertEquals("PDF#HR_Leave_Policy.pdf",
                KnowledgeIdentity.from(new KnowledgeRequest(SourceType.PDF, "HR_Leave_Policy.pdf")));
        assertEquals("WIKI#api-guidelines.md",
                KnowledgeIdentity.from(new KnowledgeRequest(SourceType.WIKI, "api-guidelines.md")));
        assertEquals("DB#faqs",
                KnowledgeIdentity.from(new KnowledgeRequest(SourceType.DATABASE, "faqs")));
    }

    @Test
    void rejectsMissingSourceType() {
        assertThrows(IllegalArgumentException.class,
                () -> KnowledgeIdentity.from(new KnowledgeRequest(null, "faqs")));
    }

    @Test
    void rejectsBlankName() {
        assertThrows(IllegalArgumentException.class,
                () -> KnowledgeIdentity.from(new KnowledgeRequest(SourceType.PDF, null)));
        assertThrows(IllegalArgumentException.class,
                () -> KnowledgeIdentity.from(new KnowledgeRequest(SourceType.PDF, "  ")));
    }

    @Test
    void rejectsCommaBecauseItIsTheTagSeparator() {
        assertThrows(IllegalArgumentException.class,
                () -> KnowledgeIdentity.from(new KnowledgeRequest(SourceType.PDF, "a,b.pdf")));
    }

    @Test
    void rejectsControlCharactersToPreventLogInjection() {
        assertThrows(IllegalArgumentException.class,
                () -> KnowledgeIdentity.from(new KnowledgeRequest(SourceType.PDF, "a\nb.pdf")));
    }

    @Test
    void rejectsOverlongName() {
        assertThrows(IllegalArgumentException.class,
                () -> KnowledgeIdentity.from(new KnowledgeRequest(SourceType.PDF, "x".repeat(256))));
    }
}
