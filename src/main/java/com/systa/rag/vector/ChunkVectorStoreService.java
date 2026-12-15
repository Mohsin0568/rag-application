package com.systa.rag.vector;

import com.systa.rag.chunking.model.Chunk;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
@Slf4j
public class ChunkVectorStoreService {

    private final VectorStore vectorStore;

    public ChunkVectorStoreService(@Qualifier("customVectorStore") final VectorStore vectorStore){
        this.vectorStore = vectorStore;
    }

    public void persistChunks(final List<Chunk> chunkList){
       final List<Document> documents =  chunkList.stream().map(chunk -> {
            final Map<String, Object> metaData = chunk.metadata();
            metaData.put("source", chunk.source());
            metaData.put("chunkIndex", chunk.chunkIndex());

            return new Document(chunk.content(), metaData);
        }).toList();

        vectorStore.add(documents);
    }
}
