package com.systa.rag.lifecycle;

import com.systa.rag.chunking.ChunkingOrchestrator;
import com.systa.rag.chunking.model.Chunk;
import com.systa.rag.ingestion.IngestionOrchestrator;
import com.systa.rag.ingestion.model.IngestedDocument;
import com.systa.rag.lifecycle.model.KnowledgeRequest;
import com.systa.rag.vector.ChunkVectorStoreService;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

@Service
@AllArgsConstructor
public class KnowledgeLifecycleService {

    private final ChunkVectorStoreService vectorStoreService;
    private final IngestionOrchestrator ingestionOrchestrator;
    private final ChunkingOrchestrator chunkingOrchestrator;

    public void ingest(final KnowledgeRequest request) throws Exception {

        // delete the vectors for given requests if exists
//        final String identity = KnowledgeIdentity.from(request);
//        vectorStoreService.delete(identity);
        final List<IngestedDocument> ingestedDocuments = ingestionOrchestrator.ingest(request);
        final List<Chunk> chunks = new ArrayList<>();
        for(IngestedDocument document : ingestedDocuments){
            chunks.addAll(chunkingOrchestrator.chunk(document));
        }
        vectorStoreService.persistChunks(chunks);
    }

    public void ingestAll() throws IOException {
        // delete all vectors before ingesting
        vectorStoreService.deleteAll();

        final List<IngestedDocument> ingestedDocuments = ingestionOrchestrator.ingestAll();
        final List<Chunk> chunks = new ArrayList<>();
        for(IngestedDocument document : ingestedDocuments){
            chunks.addAll(chunkingOrchestrator.chunk(document));
        }
        vectorStoreService.persistChunks(chunks);

    }

    public void delete(final KnowledgeRequest request) {

        final String identity = KnowledgeIdentity.from(request);
        vectorStoreService.delete(identity);
    }

    public void deleteAll(){
        vectorStoreService.deleteAll();
    }

}
