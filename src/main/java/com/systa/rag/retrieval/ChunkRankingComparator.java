package com.systa.rag.retrieval;

import com.systa.rag.chunking.model.Chunk;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeParseException;
import java.util.Comparator;
import java.util.Map;
import java.util.Optional;

/**
 * Orders chunks by source priority (PDF, then database, then WIKI), then by
 * database collection priority, then by recency (newer first).
 */
public class ChunkRankingComparator implements Comparator<Chunk> {

    private static final String DB_SOURCE = "database";

    @Override
    public int compare(final Chunk a, final Chunk b) {

        // 1. source priority
        final int sourceCompare = Integer.compare(sourcePriority(a), sourcePriority(b));
        if (sourceCompare != 0) {
            return sourceCompare;
        }

        // 2. database collection priority
        if (isDbChunk(a) && isDbChunk(b)) {
            final int collectionCompare = Integer.compare(collectionPriority(a), collectionPriority(b));
            if (collectionCompare != 0) {
                return collectionCompare;
            }
        }

        // 3. recency, newer first
        final Optional<LocalDate> dateA = extractRelevantDate(a);
        final Optional<LocalDate> dateB = extractRelevantDate(b);
        if (dateA.isPresent() && dateB.isPresent()) {
            return dateB.get().compareTo(dateA.get());
        }

        return 0;
    }

    private Optional<LocalDate> extractRelevantDate(final Chunk chunk) {
        if (!isDbChunk(chunk)) {
            return Optional.empty();
        }
        final Map<String, Object> metadata = chunk.metadata();
        final String collection = collectionOf(chunk);
        if ("release_notes".equals(collection)) {
            return toLocalDate(metadata.get("releasedDate"));
        }
        if ("announcements".equals(collection)) {
            return toLocalDate(metadata.get("effectiveFrom"));
        }
        return Optional.empty();
    }

    private Optional<LocalDate> toLocalDate(final Object value) {
        if (value instanceof Instant instant) {
            return Optional.of(instant.atZone(ZoneOffset.UTC).toLocalDate());
        }
        if (value instanceof String text && !text.isBlank()) {
            try {
                return Optional.of(Instant.parse(text).atZone(ZoneOffset.UTC).toLocalDate());
            } catch (DateTimeParseException e) {
                return Optional.empty();
            }
        }
        return Optional.empty();
    }

    private int collectionPriority(final Chunk chunk) {
        return switch (collectionOf(chunk)) {
            case "release_notes" -> 1;
            case "announcements" -> 2;
            case "faqs" -> 3;
            default -> 4;
        };
    }

    private String collectionOf(final Chunk chunk) {
        final Object collection = chunk.metadata().get("collection");
        return collection == null ? "" : collection.toString();
    }

    private boolean isDbChunk(final Chunk chunk) {
        return DB_SOURCE.equals(chunk.source());
    }

    private int sourcePriority(final Chunk chunk) {
        final String source = chunk.source() == null ? "" : chunk.source();

        return switch (source) {
            case "PDF" -> 1;
            case DB_SOURCE -> 2;
            case "WIKI" -> 3;
            default -> 4;
        };
    }
}
