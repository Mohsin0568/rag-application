package com.systa.rag.prompt;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;

import com.systa.rag.chunking.model.Chunk;
import com.systa.rag.prompt.model.PromptContext;
import com.systa.rag.retrieval.model.RetrievalResult;
import org.junit.jupiter.api.Test;

class ContextBuilderTest {

	private final ContextBuilder contextBuilder = new ContextBuilder();

	private static Chunk wikiChunk(String content) {
		return new Chunk("WIKI", content,
				Map.of("source", "WIKI", "fileName", "api-guidelines.md"), 0);
	}

	private static Chunk pdfChunk(String content) {
		return new Chunk("PDF", content,
				Map.of("source", "PDF", "fileName", "HR_Leave_Policy.pdf"), 0);
	}

	private static Chunk dbChunk(String content) {
		return new Chunk("DB", content,
				Map.of("source", "DB", "table", "faqs", "id", 5), 0);
	}

	private static Chunk unknownSourceChunk(String content) {
		return new Chunk("OTHER", content, Map.of("source", "OTHER"), 0);
	}

	@Test
	void emptyRetrievalResultProducesEmptyContext() {
		PromptContext context = contextBuilder.buildContext(new RetrievalResult(List.of()));

		assertThat(context.contextText()).isEmpty();
	}

	@Test
	void wikiChunkIsFormattedWithHeaderCitationAndTrailingBlankLine() {
		PromptContext context = contextBuilder.buildContext(
				new RetrievalResult(List.of(wikiChunk("Reset passwords from the admin console."))));

		assertThat(context.contextText())
				.isEqualTo("Context: 0\n"
						+ "[WIKI: api-guidelines.md]\n"
						+ "Reset passwords from the admin console.\n\n");
	}

	@Test
	void pdfChunkCitesFileName() {
		PromptContext context = contextBuilder.buildContext(
				new RetrievalResult(List.of(pdfChunk("Leave requests need manager approval."))));

		assertThat(context.contextText())
				.isEqualTo("Context: 0\n"
						+ "[PDF: HR_Leave_Policy.pdf]\n"
						+ "Leave requests need manager approval.\n\n");
	}

	@Test
	void dbChunkCitesTableAndId() {
		PromptContext context = contextBuilder.buildContext(
				new RetrievalResult(List.of(dbChunk("VPN access is granted by IT."))));

		assertThat(context.contextText())
				.isEqualTo("Context: 0\n"
						+ "[DB: faqs#5]\n"
						+ "VPN access is granted by IT.\n\n");
	}

	@Test
	void chunkWithUnknownSourceHasNoCitationLine() {
		PromptContext context = contextBuilder.buildContext(
				new RetrievalResult(List.of(unknownSourceChunk("Some content."))));

		assertThat(context.contextText())
				.isEqualTo("Context: 0\nSome content.\n\n");
	}

	@Test
	void multipleChunksAreNumberedSequentiallyInOrderWithTheirOwnCitations() {
		PromptContext context = contextBuilder.buildContext(new RetrievalResult(List.of(
				pdfChunk("First chunk."),
				dbChunk("Second chunk."),
				wikiChunk("Third chunk."))));

		assertThat(context.contextText()).isEqualTo(
				"Context: 0\n[PDF: HR_Leave_Policy.pdf]\nFirst chunk.\n\n"
						+ "Context: 1\n[DB: faqs#5]\nSecond chunk.\n\n"
						+ "Context: 2\n[WIKI: api-guidelines.md]\nThird chunk.\n\n");
	}

	@Test
	void chunkContentIsIncludedVerbatimIncludingMultilineText() {
		String content = "Line one.\nLine two with \"quotes\" and symbols: <>&";

		PromptContext context = contextBuilder.buildContext(
				new RetrievalResult(List.of(wikiChunk(content))));

		assertThat(context.contextText())
				.isEqualTo("Context: 0\n[WIKI: api-guidelines.md]\n" + content + "\n\n");
	}
}
