package com.systa.rag.vector;

import com.systa.rag.chunking.model.Chunk;
import com.systa.rag.config.VectorStoreConfig;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.filter.Filter;
import org.springframework.ai.vectorstore.filter.FilterExpressionBuilder;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import redis.clients.jedis.RedisClient;
import redis.clients.jedis.search.Query;
import redis.clients.jedis.search.SearchResult;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
@Slf4j
public class ChunkVectorStoreService {

    private static final int PAGE_SIZE = 1000;

    private final VectorStore vectorStore;
    private final RedisClient redisClient;

    public ChunkVectorStoreService(@Qualifier("customVectorStore") final VectorStore vectorStore,
                                   final RedisClient redisClient){
        this.vectorStore = vectorStore;
        this.redisClient = redisClient;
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
        // Spring AI's TAG filter does not escape '#' or '.', so identities such as
        // "PDF#file.pdf" match nothing through it. Look the ids up with our own escaping.
        final List<String> ids = findIds(identity);
        deleteIds(ids);
        log.info("{} embeddings for identity {} have been deleted", ids.size(), identity);
    }

    /** Ids of every stored chunk for the identity. Only matches exact identity values. */
    public List<String> findIds(final String identity){
        validateIdentity(identity);
        return findIdsByQuery("@identity:{" + escapeTag(identity) + "}");
    }

    /** Ids of every stored chunk in the index. */
    public List<String> findAllIds(){
        return findIdsByQuery("*");
    }

    public void deleteIds(final List<String> ids){
        if (!ids.isEmpty()) {
            vectorStore.delete(ids);
        }
    }

    private List<String> findIdsByQuery(final String query){
        final List<String> ids = new ArrayList<>();
        int offset = 0;
        while (true) {
            final SearchResult result = redisClient.ftSearch(VectorStoreConfig.INDEX_NAME,
                    new Query(query).setNoContent().limit(offset, PAGE_SIZE));
            final List<redis.clients.jedis.search.Document> docs = result.getDocuments();
            for (redis.clients.jedis.search.Document doc : docs) {
                // keys look like "embedding:<uuid>"; the store expects the id without its prefix
                final String key = doc.getId();
                ids.add(key.substring(key.indexOf(':') + 1));
            }
            if (docs.size() < PAGE_SIZE) {
                return ids;
            }
            offset += PAGE_SIZE;
        }
    }

    private static void validateIdentity(final String identity){
        if (identity == null || identity.isBlank()) {
            throw new IllegalArgumentException("identity is required");
        }
        for (int i = 0; i < identity.length(); i++) {
            final char c = identity.charAt(i);
            // ',' is the TAG separator; control characters must not reach logs or queries
            if (c == ',' || Character.isISOControl(c)) {
                throw new IllegalArgumentException("identity contains an unsupported character");
            }
        }
    }

    /**
     * Escapes ASCII punctuation for a RediSearch TAG query. The query grammar's special
     * characters are all ASCII; a backslash before a non-ASCII character (e.g. an emoji or
     * an em dash) makes the match fail, so those are passed through unchanged.
     */
    static String escapeTag(final String value){
        final StringBuilder sb = new StringBuilder(value.length());
        value.codePoints().forEach(cp -> {
            if (cp < 128 && !Character.isLetterOrDigit(cp) && cp != '_') {
                sb.append('\\');
            }
            sb.appendCodePoint(cp);
        });
        return sb.toString();
    }
}
