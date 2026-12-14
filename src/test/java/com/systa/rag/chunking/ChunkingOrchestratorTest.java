package com.systa.rag.chunking;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;

import com.systa.rag.chunking.model.Chunk;
import com.systa.rag.ingestion.model.IngestedDocument;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ChunkingOrchestratorTest {

	@Mock
	private DatabaseChunking databaseChunking;

	@Mock
	private FixedSizeChunker fixedSizeChunker;

	@Mock
	private WikiSemanticChunking wikiSemanticChunking;

	private ChunkingOrchestrator orchestrator() {
		return new ChunkingOrchestrator(databaseChunking, fixedSizeChunker, wikiSemanticChunking);
	}

	private static IngestedDocument document(String source) {
		return new IngestedDocument(source, "content for " + source, Map.of("fileName", "doc"));
	}

	@Test
	void wikiDocumentIsChunkedSemantically() {
		IngestedDocument wiki = document("WIKI");
		List<Chunk> expected = List.of(
				new Chunk("WIKI", "# Heading", Map.of("fileName", "doc", "index", 0), 0));
		when(wikiSemanticChunking.chunks(wiki)).thenReturn(expected);

		List<Chunk> result = orchestrator().chunk(wiki);

		assertThat(result).containsExactly(
				new Chunk("WIKI", "# Heading", Map.of("fileName", "doc", "index", 0), 0));
		verify(wikiSemanticChunking).chunks(wiki);
		verifyNoInteractions(fixedSizeChunker, databaseChunking);
	}

	@Test
	void pdfDocumentIsChunkedWithFixedSizeOf500AndOverlapOf100() {
		IngestedDocument pdf = document("PDF");
		List<Chunk> expected = List.of(
				new Chunk("PDF", "pdf chunk", Map.of("fileName", "doc", "index", 0), 0));
		when(fixedSizeChunker.chunk(pdf, 500, 100)).thenReturn(expected);

		List<Chunk> result = orchestrator().chunk(pdf);

		assertThat(result).containsExactly(
				new Chunk("PDF", "pdf chunk", Map.of("fileName", "doc", "index", 0), 0));
		verify(fixedSizeChunker).chunk(pdf, 500, 100);
		verifyNoInteractions(wikiSemanticChunking, databaseChunking);
	}

	@Test
	void dbDocumentIsChunkedByDatabaseChunking() {
		IngestedDocument db = document("DB");
		List<Chunk> expected = List.of(
				new Chunk("database", "db content", Map.of("fileName", "doc"), 0));
		when(databaseChunking.chunks(db)).thenReturn(expected);

		List<Chunk> result = orchestrator().chunk(db);

		assertThat(result).containsExactly(
				new Chunk("database", "db content", Map.of("fileName", "doc"), 0));
		verify(databaseChunking).chunks(db);
		verifyNoInteractions(wikiSemanticChunking, fixedSizeChunker);
	}

	@Test
	void unsupportedSourceIsRejectedWithoutCallingAnyChunker() {
		IngestedDocument unknown = document("EMAIL");

		assertThatThrownBy(() -> orchestrator().chunk(unknown))
				.isInstanceOf(IllegalArgumentException.class)
				.hasMessage("Unsupported source type: EMAIL");
		verifyNoInteractions(wikiSemanticChunking, fixedSizeChunker, databaseChunking);
	}
}
