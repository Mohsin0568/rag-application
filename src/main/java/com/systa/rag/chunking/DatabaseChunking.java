package com.systa.rag.chunking;

import com.systa.rag.chunking.model.Chunk;
import com.systa.rag.ingestion.model.IngestedDocument;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@Slf4j
public class DatabaseChunking {

    public List<Chunk> chunks(final IngestedDocument ingestedDocument){

        return List.of(new Chunk(
                "database", ingestedDocument.content(), ingestedDocument.metaData(), 0
        ));

    }
}
