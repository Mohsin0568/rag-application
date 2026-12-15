package com.systa.rag.chunking;

import com.systa.rag.chunking.model.Chunk;
import com.systa.rag.ingestion.model.IngestedDocument;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@Slf4j
public class DatabaseChunking {

    public List<Chunk> chunks(final IngestedDocument ingestedDocument){
        final Map<String, Object> metadata = new HashMap<>(ingestedDocument.metaData());
        return List.of(new Chunk(
                "database", ingestedDocument.content(), metadata, 0
        ));

    }
}
