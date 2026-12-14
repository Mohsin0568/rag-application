package com.systa.rag.chunking;

import com.systa.rag.chunking.model.Chunk;
import com.systa.rag.ingestion.model.IngestedDocument;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@Slf4j
public class FixedSizeChunker {

    public List<Chunk> chunk(final IngestedDocument ingestedDocument, final int chunkSize){
        return chunk(ingestedDocument, chunkSize, 0);
    }

    public List<Chunk> chunk(final IngestedDocument ingestedDocument, final int chunkSize, final int overlap){
        if (chunkSize <= 0) {
            throw new IllegalArgumentException("chunkSize must be > 0, was " + chunkSize);
        }
        if (overlap < 0 || overlap >= chunkSize) {
            throw new IllegalArgumentException("overlap must be in [0, chunkSize), was " + overlap);
        }
        final List<Chunk> chunks = new ArrayList<>();
        final String content = ingestedDocument.content();
        int start = 0, end = content.length(), chunkIndex = 0;
        while(start < end){
            final int endIndex = Math.min(start + chunkSize, end);
            final String chunkContent = content.substring(start, endIndex);
            final Map<String, Object> metadata = new HashMap<>(ingestedDocument.metaData());
            metadata.put("index", chunkIndex);
            metadata.put("chunkingSize", chunkSize);
            metadata.put("overlapping", overlap);
            chunks.add(new Chunk(
                    ingestedDocument.source(),
                    chunkContent,
                    metadata,
                    chunkIndex
            ));
            if (endIndex >= end) {
                break;
            }
            start = endIndex - overlap;
            chunkIndex += 1;
        }
        log.info("Total chunks created are {}", chunkIndex+1);
        return chunks;
    }
}
