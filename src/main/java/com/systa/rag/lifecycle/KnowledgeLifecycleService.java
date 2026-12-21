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
import java.util.concurrent.locks.ReentrantLock;

@Service
@AllArgsConstructor
public class KnowledgeLifecycleService {

    private final ChunkVectorStoreService vectorStoreService;
    private final IngestionOrchestrator ingestionOrchestrator;
    private final ChunkingOrchestrator chunkingOrchestrator;

    // serializes writes so concurrent ingest/delete calls cannot interleave and duplicate chunks
    private final ReentrantLock lock = new ReentrantLock();

    /**
     * Replaces the chunks for the request's identity. New chunks are stored first and the old
     * ones are removed only after that succeeds, so a failed ingest keeps the existing knowledge.
     */
    public void ingest(final KnowledgeRequest request) throws Exception {
        final String identity = KnowledgeIdentity.from(request);

        lock.lock();
        try {
            final List<Chunk> chunks = chunk(ingestionOrchestrator.ingest(request));
            requireChunks(chunks, identity);

            final List<String> oldIds = vectorStoreService.findIds(identity);
            vectorStoreService.persistChunks(chunks);
            vectorStoreService.deleteIds(oldIds);
        } finally {
            lock.unlock();
        }
    }

    public void ingestAll() throws IOException {
        lock.lock();
        try {
            final List<Chunk> chunks = chunk(ingestionOrchestrator.ingestAll());
            requireChunks(chunks, "all knowledge");

            final List<String> oldIds = vectorStoreService.findAllIds();
            vectorStoreService.persistChunks(chunks);
            vectorStoreService.deleteIds(oldIds);
        } finally {
            lock.unlock();
        }
    }

    public void delete(final KnowledgeRequest request) {
        final String identity = KnowledgeIdentity.from(request);

        lock.lock();
        try {
            vectorStoreService.delete(identity);
        } finally {
            lock.unlock();
        }
    }

    public void deleteAll(){
        lock.lock();
        try {
            vectorStoreService.deleteAll();
        } finally {
            lock.unlock();
        }
    }

    private List<Chunk> chunk(final List<IngestedDocument> ingestedDocuments) {
        final List<Chunk> chunks = new ArrayList<>();
        for (IngestedDocument document : ingestedDocuments) {
            chunks.addAll(chunkingOrchestrator.chunk(document));
        }
        return chunks;
    }

    // An empty result would delete the old chunks and add nothing, so refuse it instead.
    private static void requireChunks(final List<Chunk> chunks, final String target) {
        if (chunks.isEmpty()) {
            throw new IllegalArgumentException("No chunks were produced for " + target
                    + "; existing vectors were kept");
        }
    }

}
