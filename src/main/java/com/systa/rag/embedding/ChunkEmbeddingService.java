package com.systa.rag.embedding;

import com.systa.rag.chunking.model.Chunk;
import com.systa.rag.embedding.model.EmbeddedChunk;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.stereotype.Service;

@Service
@AllArgsConstructor
@Slf4j
public class ChunkEmbeddingService {

    private final EmbeddingModel embeddingModel;

    public EmbeddedChunk embed(final Chunk chunk){
        final float[] vector = embeddingModel.embed(chunk.content());
        log.info("vector size for document type {} is {}", chunk.source(), vector.length);
        return new EmbeddedChunk(chunk, vector);
    }
}
