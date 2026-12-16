package com.systa.rag.lifecycle;

import com.systa.rag.lifecycle.model.KnowledgeRequest;
import com.systa.rag.lifecycle.model.SourceType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.io.IOException;

@SpringBootTest
public class KnowledgeLifecycleServiceTest {
    @Autowired
    private KnowledgeLifecycleService knowledgeLifecycleService;

    @Test
    void testDeleteAll() {
        knowledgeLifecycleService.deleteAll();
    }

    @Test
    void ingestAll() throws Exception {

//        knowledgeLifecycleService.deleteAll();
//        knowledgeLifecycleService.ingestAll();
        knowledgeLifecycleService.ingest(new KnowledgeRequest(SourceType.PDF, "HR_Leave_Policy.pdf"));

    }
}
