package com.systa.rag.retrieval;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.systa.rag.chunking.model.Chunk;
import org.junit.jupiter.api.Test;

class ChunkRankingComparatorTest {

	private final ChunkRankingComparator comparator = new ChunkRankingComparator();

	private static Chunk pdf(String content) {
		return new Chunk("PDF", content, Map.of("source", "PDF"), 0);
	}

	private static Chunk wiki(String content) {
		return new Chunk("WIKI", content, Map.of("source", "WIKI"), 0);
	}

	private static Chunk faq(String content) {
		return new Chunk("database", content,
				Map.of("source", "database", "collection", "faqs"), 0);
	}

	private static Chunk announcement(String content, String effectiveFrom) {
		return new Chunk("database", content,
				Map.of("source", "database", "collection", "announcements", "effectiveFrom", effectiveFrom), 0);
	}

	private static Chunk releaseNote(String content, String releasedDate) {
		return new Chunk("database", content,
				Map.of("source", "database", "collection", "release_notes", "releasedDate", releasedDate), 0);
	}

	private List<Chunk> sorted(Chunk... chunks) {
		List<Chunk> list = new ArrayList<>(List.of(chunks));
		list.sort(comparator);
		return list;
	}

	@Test
	void sourcesAreOrderedPdfThenDatabaseThenWiki() {
		List<Chunk> result = sorted(wiki("w"), faq("f"), pdf("p"));

		assertThat(result).containsExactly(pdf("p"), faq("f"), wiki("w"));
	}

	@Test
	void databaseChunksAreOrderedByCollectionReleaseNotesThenAnnouncementsThenFaqs() {
		List<Chunk> result = sorted(
				faq("f"),
				announcement("a", "2026-01-01T00:00:00Z"),
				releaseNote("r", "2026-01-01T00:00:00Z"));

		assertThat(result).containsExactly(
				releaseNote("r", "2026-01-01T00:00:00Z"),
				announcement("a", "2026-01-01T00:00:00Z"),
				faq("f"));
	}

	@Test
	void releaseNotesAreOrderedNewerFirst() {
		List<Chunk> result = sorted(
				releaseNote("old", "2025-01-10T00:00:00Z"),
				releaseNote("new", "2026-03-02T00:00:00Z"));

		assertThat(result).extracting(Chunk::content).containsExactly("new", "old");
	}

	@Test
	void announcementsAreOrderedByEffectiveFromNewerFirst() {
		List<Chunk> result = sorted(
				announcement("old", "2025-06-01T00:00:00Z"),
				announcement("new", "2026-06-01T00:00:00Z"));

		assertThat(result).extracting(Chunk::content).containsExactly("new", "old");
	}

	@Test
	void chunksWithoutDatesKeepTheirRelativeOrder() {
		List<Chunk> result = sorted(faq("first"), faq("second"));

		assertThat(result).extracting(Chunk::content).containsExactly("first", "second");
	}

	@Test
	void chunkWithMissingCollectionDoesNotThrow() {
		Chunk noCollection = new Chunk("database", "orphan", Map.of("source", "database"), 0);

		List<Chunk> result = sorted(faq("f"), noCollection);

		assertThat(result).extracting(Chunk::content).containsExactly("f", "orphan");
	}
}
