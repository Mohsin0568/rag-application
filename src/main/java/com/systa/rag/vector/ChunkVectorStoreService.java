package com.systa.rag.vector;

import com.systa.rag.chunking.model.Chunk;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.filter.Filter;
import org.springframework.ai.vectorstore.filter.FilterExpressionBuilder;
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

    public void deleteAll(){
        final FilterExpressionBuilder filterExpressionBuilder = new FilterExpressionBuilder();
        final Filter.Expression filter = filterExpressionBuilder.gte("chunkIndex", -1).build();
        final SearchRequest searchRequest = SearchRequest.builder().query(" ")
                .filterExpression(filter)
                .topK(10)
                .build();
        while(!vectorStore.similaritySearch(searchRequest).isEmpty()){
            vectorStore.delete(filter);
        }
        log.info("All embeddings from vector store have been deleted");
    }

    public void delete(final String identity){
        final FilterExpressionBuilder filterExpressionBuilder = new FilterExpressionBuilder();
        vectorStore.delete(filterExpressionBuilder.eq("identity", identity).build());
        log.info("Embeddings for identity {} has been deleted", identity);
    }
}
