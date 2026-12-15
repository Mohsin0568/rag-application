package com.systa.rag.retrieval;

import com.systa.rag.chunking.model.Chunk;
import com.systa.rag.retrieval.model.RetrievalResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
@Slf4j
public class RetrievalService {

    // Fetch more candidates than the limit so that filtering does not leave fewer results than available.
    private static final int CANDIDATE_POOL = 20;

    private final VectorStore vectorStore;

    private final ChunkRankingComparator chunkRankingComparator = new ChunkRankingComparator();

    public RetrievalService(@Qualifier("customVectorStore") final VectorStore vectorStore){
        this.vectorStore = vectorStore;
    }

    public RetrievalResult retrieve(final String query){
        log.info("Retrieving chunks for user query {}", query);

        final SearchRequest searchRequest = SearchRequest.builder()
                .query(query)
                .topK(CANDIDATE_POOL)
                .build();

        List<Document> documents = vectorStore.similaritySearch(searchRequest);
        log.info("Vector store returned {} documents ", documents.size());

        List<Chunk> chunks = documents.stream()
                .map(this :: toChunk)
                .filter(this :: isAllowed)
                .sorted(chunkRankingComparator)
                .toList();
        log.info("{} chunks remain after metadata filtering", chunks.size());

        return new RetrievalResult(chunks);
    }

    /**
     * Metadata filter applied before chunks are returned:
     * WIKI and PDF chunks are always allowed; DB chunks depend on their collection;
     * anything unrecognised is excluded.
     */
    private boolean isAllowed(final Chunk chunk){
        final String source = chunk.source();
        if ("WIKI".equals(source) || "PDF".equals(source)) {
            return true;
        }
        if ("database".equals(source)) {
            final Map<String, Object> metadata = chunk.metadata();
            final Object collection = metadata.get("collection");
            if ("faqs".equals(collection)) {
                return !"RESTRICTED".equalsIgnoreCase(String.valueOf(metadata.get("visibility")));
            }
            if ("announcements".equals(collection)) {
                return isActive(metadata);
            }
            if ("release_notes".equals(collection)) {
                return true;
            }
        }
        log.debug("Excluding chunk from source {} and collection {}", source, chunk.metadata().get("collection"));
        return false;
    }

    /** Active means now is on or after effectiveFrom and, when effectiveTo is set, on or before it. */
    private boolean isActive(final Map<String, Object> metadata){
        final Optional<Instant> from = toInstant(metadata.get("effectiveFrom"));
        if (from.isEmpty() || Instant.now().isBefore(from.get())) {
            return false;
        }
        final Object to = metadata.get("effectiveTo");
        if (to == null || to.toString().isBlank()) {
            return true;
        }
        return toInstant(to).map(end -> !Instant.now().isAfter(end)).orElse(false);
    }

    private Optional<Instant> toInstant(final Object value){
        if (value instanceof Instant instant) {
            return Optional.of(instant);
        }
        if (value instanceof String text && !text.isBlank()) {
            try {
                return Optional.of(Instant.parse(text));
            } catch (DateTimeParseException e) {
                return Optional.empty();
            }
        }
        return Optional.empty();
    }

    private Chunk toChunk(final Document document){
        final String content = document.getText();
        final Map<String, Object> metadata = new HashMap<>(document.getMetadata());
        int chunkIndex = 0;
        Object chunkIndexValue = metadata.get("chunkIndex");
        if(chunkIndexValue != null){
            chunkIndex = Integer.parseInt(chunkIndexValue.toString());
        }
        return new Chunk( (String) metadata.get("source"),
                content,
                metadata,
                chunkIndex
                );
    }
}
