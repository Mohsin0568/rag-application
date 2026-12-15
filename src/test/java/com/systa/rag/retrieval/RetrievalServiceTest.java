package com.systa.rag.retrieval;

import com.systa.rag.chunking.model.Chunk;
import com.systa.rag.retrieval.model.RetrievalResult;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Slf4j
class RetrievalServiceTest {

    @Autowired
    private RetrievalService retrievalService;

    @Test
    void retrieveTest(){
        final RetrievalResult retrievalResult =
                retrievalService.retrieve("What is the leave carry forward policy");

        log.info("Retrieval result - chunks found {}", retrievalResult.chunks().size());

        for(Chunk chunk: retrievalResult.chunks()){
            log.info("metadata {}", chunk.metadata());
            log.info("Contents {}", chunk.content());

        }
    }
}