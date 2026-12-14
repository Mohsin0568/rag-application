package com.systa.rag.chunking;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.systa.rag.chunking.model.Chunk;
import com.systa.rag.ingestion.model.IngestedDocument;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

class FixedSizeChunkerTest {

	private final FixedSizeChunker chunker = new FixedSizeChunker();

	private static IngestedDocument document(String source, String content, Map<String, Object> metaData) {
		return new IngestedDocument(source, content, metaData);
	}

	private static IngestedDocument document(String content) {
		return document("source.txt", content, Map.of());
	}

	@Test
	void emptyContentProducesNoChunks() {
		List<Chunk> chunks = chunker.chunk(document(""), 10);

		assertThat(chunks).isEmpty();
	}

	@Test
	void contentShorterThanChunkSizeProducesSingleChunk() {
		List<Chunk> chunks = chunker.chunk(document("hello"), 10);

		assertThat(chunks).containsExactly(
				new Chunk("source.txt", "hello", Map.of("index", 0, "chunkingSize", 10, "overlapping", 0), 0));
	}

	@Test
	void contentExactlyChunkSizeProducesSingleChunk() {
		List<Chunk> chunks = chunker.chunk(document("abcde"), 5);

		assertThat(chunks).containsExactly(
				new Chunk("source.txt", "abcde", Map.of("index", 0, "chunkingSize", 5, "overlapping", 0), 0));
	}

	@Test
	void contentIsSplitIntoEqualSizedChunksWhenDivisible() {
		List<Chunk> chunks = chunker.chunk(document("abcdefghi"), 3);

		assertThat(chunks).extracting(Chunk::content)
				.containsExactly("abc", "def", "ghi");
	}

	@Test
	void lastChunkHoldsTheRemainderWhenNotDivisible() {
		List<Chunk> chunks = chunker.chunk(document("abcdefgh"), 3);

		assertThat(chunks).extracting(Chunk::content)
				.containsExactly("abc", "def", "gh");
	}

	@Test
	void chunkSizeOfOneProducesOneChunkPerCharacter() {
		List<Chunk> chunks = chunker.chunk(document("xyz"), 1);

		assertThat(chunks).extracting(Chunk::content)
				.containsExactly("x", "y", "z");
	}

	@Test
	void chunksConcatenateBackToOriginalContent() {
		String content = "The quick brown fox jumps over the lazy dog";

		List<Chunk> chunks = chunker.chunk(document(content), 7);

		String rebuilt = chunks.stream().map(Chunk::content).reduce("", String::concat);
		assertThat(rebuilt).isEqualTo(content);
	}

	@Test
	void chunkIndexesAreSequentialStartingAtZero() {
		List<Chunk> chunks = chunker.chunk(document("abcdefghij"), 3);

		assertThat(chunks).extracting(Chunk::chunkIndex)
				.containsExactly(0, 1, 2, 3);
	}

	@Test
	void everyChunkCarriesTheDocumentSource() {
		List<Chunk> chunks = chunker.chunk(document("PDF", "abcdef", Map.of()), 2);

		assertThat(chunks).isNotEmpty()
				.extracting(Chunk::source)
				.containsOnly("PDF");
	}

	@Test
	void metadataIsCopiedFromDocumentAndIndexIsAdded() {
		Map<String, Object> original = new HashMap<>();
		original.put("fileName", "policy.pdf");
		original.put("pages", 4);

		List<Chunk> chunks = chunker.chunk(document("PDF", "abcdef", original), 3);

		Map<String, Object> expectedMetadata0 = Map.of(
				"fileName", "policy.pdf", "pages", 4, "index", 0, "chunkingSize", 3, "overlapping", 0);
		Map<String, Object> expectedMetadata1 = Map.of(
				"fileName", "policy.pdf", "pages", 4, "index", 1, "chunkingSize", 3, "overlapping", 0);
		assertThat(chunks).containsExactly(
				new Chunk("PDF", "abc", expectedMetadata0, 0),
				new Chunk("PDF", "def", expectedMetadata1, 1));
	}

	@Test
	void metadataIndexMatchesChunkIndex() {
		List<Chunk> chunks = chunker.chunk(document("abcdefghij"), 2);

		assertThat(chunks).allSatisfy(chunk ->
				assertThat(chunk.metadata()).containsEntry("index", chunk.chunkIndex()));
	}

	@Test
	void existingIndexMetadataIsOverwrittenByChunkIndex() {
		Map<String, Object> metaData = Map.of("index", "original-value");

		List<Chunk> chunks = chunker.chunk(document("PDF", "abcd", metaData), 2);

		assertThat(chunks).extracting(chunk -> chunk.metadata().get("index"))
				.containsExactly(0, 1);
	}

	@Test
	void sourceMetadataMapIsNotModified() {
		Map<String, Object> metaData = new HashMap<>();
		metaData.put("fileName", "policy.pdf");

		chunker.chunk(document("PDF", "abcdef", metaData), 2);

		assertThat(metaData).containsOnlyKeys("fileName");
	}

	@Test
	void chunkMetadataMapsAreIndependentOfEachOther() {
		List<Chunk> chunks = chunker.chunk(document("abcdef"), 2);

		chunks.get(0).metadata().put("extra", "only-first");

		assertThat(chunks.get(1).metadata()).doesNotContainKey("extra");
	}

	@Test
	@Timeout(5)
	void zeroChunkSizeIsRejected() {
		IngestedDocument document = document("abcdef");

		assertThatThrownBy(() -> chunker.chunk(document, 0))
				.isInstanceOf(IllegalArgumentException.class)
				.hasMessageContaining("chunkSize must be > 0");
	}

	@Test
	@Timeout(5)
	void negativeChunkSizeIsRejected() {
		IngestedDocument document = document("abcdef");

		assertThatThrownBy(() -> chunker.chunk(document, -1))
				.isInstanceOf(IllegalArgumentException.class)
				.hasMessageContaining("chunkSize must be > 0");
	}

	@Test
	@Timeout(5)
	void overlapRepeatsCharactersAcrossNeighbouringChunks() {
		List<Chunk> chunks = chunker.chunk(document("PDF", "abcdefgh", Map.of()), 4, 2);

		assertThat(chunks).containsExactly(
				new Chunk("PDF", "abcd", Map.of("index", 0, "chunkingSize", 4, "overlapping", 2), 0),
				new Chunk("PDF", "cdef", Map.of("index", 1, "chunkingSize", 4, "overlapping", 2), 1),
				new Chunk("PDF", "efgh", Map.of("index", 2, "chunkingSize", 4, "overlapping", 2), 2));
	}

	@Test
	@Timeout(5)
	void overlapOfOneWithRemainderInLastChunk() {
		List<Chunk> chunks = chunker.chunk(document("abcdefghi"), 3, 1);

		assertThat(chunks).extracting(Chunk::content)
				.containsExactly("abc", "cde", "efg", "ghi");
	}

	@Test
	@Timeout(5)
	void overlapEqualToChunkSizeIsRejected() {
		IngestedDocument document = document("abcdefgh");

		assertThatThrownBy(() -> chunker.chunk(document, 4, 4))
				.isInstanceOf(IllegalArgumentException.class)
				.hasMessageContaining("overlap must be in [0, chunkSize)");
	}

	@Test
	@Timeout(5)
	void negativeOverlapIsRejected() {
		IngestedDocument document = document("abcdefgh");

		assertThatThrownBy(() -> chunker.chunk(document, 4, -1))
				.isInstanceOf(IllegalArgumentException.class)
				.hasMessageContaining("overlap must be in [0, chunkSize)");
	}

	@Test
	@Timeout(5)
	void contentShorterThanChunkSizeIsSingleChunkWhenOverlapping() {
		List<Chunk> chunks = chunker.chunk(document("hello"), 10, 2);

		assertThat(chunks).containsExactly(
				new Chunk("source.txt", "hello", Map.of("index", 0, "chunkingSize", 10, "overlapping", 2), 0));
	}
}
