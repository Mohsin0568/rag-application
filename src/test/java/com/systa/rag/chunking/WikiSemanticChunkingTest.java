package com.systa.rag.chunking;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import com.systa.rag.chunking.model.Chunk;
import com.systa.rag.ingestion.model.IngestedDocument;
import org.junit.jupiter.api.Test;

class WikiSemanticChunkingTest {

	private static final String FILE_NAME = "api-guidelines.md";

	private final WikiSemanticChunking chunker = new WikiSemanticChunking();

	/** Builds the document exactly as WikiPageIngestionService does for one wiki page. */
	private static IngestedDocument wikiDocument(String fileName, String content) {
		return new IngestedDocument("WIKI", content, Map.of("fileName", fileName, "fileSize", content.length()));
	}

	private static String readWikiPage(String fileName) throws IOException {
		return Files.readString(Path.of("data/wiki", fileName), StandardCharsets.UTF_8);
	}

	private static Chunk expectedChunk(int index, String content, int fileSize) {
		return new Chunk(
				"WIKI",
				content,
				Map.of("fileName", FILE_NAME, "fileSize", fileSize, "index", index),
				index);
	}

	@Test
	void wikiPageIsSplitIntoOneChunkPerHeadingSection() throws IOException {
		String content = readWikiPage(FILE_NAME);
		IngestedDocument document = wikiDocument(FILE_NAME, content);
		int fileSize = content.length();

		List<Chunk> chunks = chunker.chunks(document);

		assertThat(chunks).containsExactly(
				expectedChunk(0, """
						# API Guidelines at NexaCorp
						""".strip(), fileSize),
				expectedChunk(1, """
						## Purpose
						This document defines the standard guidelines for designing, building, and maintaining APIs at NexaCorp.
						All teams are expected to follow these guidelines to ensure consistency, security, and reliability.
						""".strip(), fileSize),
				expectedChunk(2, """
						## API Design Principles
						- APIs should be RESTful and resource-oriented
						- Use clear and consistent naming conventions
						- Avoid breaking changes whenever possible
						- Version APIs explicitly when changes are required
						""".strip(), fileSize),
				expectedChunk(3, """
						## Authentication & Authorization
						- All APIs must be secured using the centralized authentication system
						- Authorization checks must be enforced at the service layer
						- Sensitive endpoints require elevated privileges
						""".strip(), fileSize),
				expectedChunk(4, """
						## Error Handling
						- Use standard HTTP status codes
						- Error responses must include meaningful error messages
						- Avoid exposing internal implementation details in errors
						""".strip(), fileSize),
				expectedChunk(5, """
						## Logging & Monitoring
						- All APIs must log incoming requests and responses (excluding sensitive data)
						- Errors and latency metrics must be monitored
						- Critical APIs should have alerts configured
						""".strip(), fileSize),
				expectedChunk(6, """
						## Rate Limiting
						- Public-facing APIs must enforce rate limits
						- Internal APIs may apply rate limits based on usage patterns
						- Abuse or excessive usage must be flagged automatically
						""".strip(), fileSize),
				expectedChunk(7, """
						## Related Documentation
						Refer to the Authentication Flow and Authorization Model documents for security-related guidelines.
						""".strip(), fileSize));
	}

	@Test
	void emptyContentProducesNoChunks() {
		List<Chunk> chunks = chunker.chunks(wikiDocument(FILE_NAME, ""));

		assertThat(chunks).isEmpty();
	}

	@Test
	void whitespaceOnlyContentProducesNoChunks() {
		List<Chunk> chunks = chunker.chunks(wikiDocument(FILE_NAME, "\n   \n\t\n"));

		assertThat(chunks).isEmpty();
	}
}
