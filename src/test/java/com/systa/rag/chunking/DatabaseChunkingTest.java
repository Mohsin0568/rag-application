package com.systa.rag.chunking;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;

import com.systa.rag.chunking.model.Chunk;
import com.systa.rag.ingestion.model.IngestedDocument;
import org.junit.jupiter.api.Test;

class DatabaseChunkingTest {

	private final DatabaseChunking chunker = new DatabaseChunking();

	@Test
	void faqDocumentBecomesSingleChunkWithSameContentAndMetadata() {
		Map<String, Object> metaData = Map.of(
				"collection", "faqs",
				"id", 7,
				"department", "HR",
				"visibility", "INTERNAL");
		IngestedDocument document = new IngestedDocument(
				"DB",
				"Question: How do I request leave?\nAnswer: Submit a request in the HR portal.",
				metaData);

		List<Chunk> chunks = chunker.chunks(document);

		assertThat(chunks).containsExactly(new Chunk(
				"database",
				"Question: How do I request leave?\nAnswer: Submit a request in the HR portal.",
				Map.of("collection", "faqs", "id", 7, "department", "HR", "visibility", "INTERNAL"),
				0));
	}

	@Test
	void announcementContentKeepsItsLineBreaks() {
		String content = "Subject: Office closure\nThe office will be closed on Friday.\nPlease plan ahead.";
		IngestedDocument document = new IngestedDocument(
				"DB",
				content,
				Map.of("collection", "announcements", "id", 3, "category", "GENERAL", "sourceType", "EMAIL"));

		List<Chunk> chunks = chunker.chunks(document);

		assertThat(chunks).containsExactly(new Chunk(
				"database",
				content,
				Map.of("collection", "announcements", "id", 3, "category", "GENERAL", "sourceType", "EMAIL"),
				0));
	}

	@Test
	void sourceIsAlwaysLabelledDatabaseRegardlessOfDocumentSource() {
		IngestedDocument document = new IngestedDocument(
				"DB",
				"Release 2.0 notes",
				Map.of("collection", "releaseNotes"));

		List<Chunk> chunks = chunker.chunks(document);

		assertThat(chunks).extracting(Chunk::source).containsExactly("database");
	}

	@Test
	void emptyContentStillProducesOneEmptyChunk() {
		IngestedDocument document = new IngestedDocument("DB", "", Map.of("collection", "faqs"));

		List<Chunk> chunks = chunker.chunks(document);

		assertThat(chunks).containsExactly(new Chunk(
				"database", "", Map.of("collection", "faqs"), 0));
	}

	@Test
	void documentWithNoMetadataProducesChunkWithEmptyMetadata() {
		IngestedDocument document = new IngestedDocument("DB", "Some content", Map.of());

		List<Chunk> chunks = chunker.chunks(document);

		assertThat(chunks).containsExactly(new Chunk(
				"database", "Some content", Map.of(), 0));
	}
}
