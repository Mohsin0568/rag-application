package com.systa.rag.chunking;

import com.systa.rag.chunking.model.Chunk;
import com.systa.rag.ingestion.model.IngestedDocument;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@AllArgsConstructor
public class ChunkingOrchestrator {

    private final DatabaseChunking databaseChunking;
    private final FixedSizeChunker fixedSizeChunker;
    private final WikiSemanticChunking wikiSemanticChunking;

    public List<Chunk> chunk(final IngestedDocument ingestedDocument){

        return switch (ingestedDocument.source()){
            case "WIKI" ->
                wikiSemanticChunking.chunks(ingestedDocument);
            case "PDF" ->
                fixedSizeChunker.chunk(ingestedDocument, 500, 100);
            case "DB" ->
                databaseChunking.chunks(ingestedDocument);
            default ->
                throw new IllegalArgumentException("Unsupported source type: " + ingestedDocument.source());
        };

    }
}
