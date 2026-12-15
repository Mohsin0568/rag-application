package com.systa.rag.retrieval;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;

import com.systa.rag.chunking.model.Chunk;
import com.systa.rag.retrieval.model.RetrievalResult;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.VectorStore;

@ExtendWith(MockitoExtension.class)
class RetrievalMetadataFilterTest {

	@Mock
	private VectorStore vectorStore;

	private RetrievalService service() {
		return new RetrievalService(vectorStore);
	}

	private void searchReturns(Document... documents) {
		when(vectorStore.similaritySearch(any(org.springframework.ai.vectorstore.SearchRequest.class)))
				.thenReturn(List.of(documents));
	}

	private static Document wiki(int index) {
		return new Document("wiki text " + index, Map.of("source", "WIKI", "chunkIndex", index));
	}

	private static Document pdf(int index) {
		return new Document("pdf text " + index, Map.of("source", "PDF", "chunkIndex", index));
	}

	private static Document faq(String visibility) {
		return new Document("faq " + visibility,
				Map.of("source", "database", "collection", "faqs", "visibility", visibility, "chunkIndex", 0));
	}

	private static Document announcement(String effectiveFrom, String effectiveTo) {
		return new Document("announcement " + effectiveFrom,
				Map.of("source", "database", "collection", "announcements",
						"effectiveFrom", effectiveFrom, "effectiveTo", effectiveTo, "chunkIndex", 0));
	}

	private static Document releaseNote(String version) {
		return new Document("release " + version,
				Map.of("source", "database", "collection", "release_notes", "version", version, "chunkIndex", 0));
	}

	private static String daysFromNow(long days) {
		return Instant.now().plus(days, ChronoUnit.DAYS).toString();
	}

	@Test
	void wikiAndPdfChunksAreAlwaysReturned() {
		searchReturns(wiki(0), pdf(1));

		RetrievalResult result = service().retrieve("policy");

		// Ranked by source priority: PDF before WIKI.
		assertThat(result.chunks()).containsExactly(
				new Chunk("PDF", "pdf text 1", Map.of("source", "PDF", "chunkIndex", 1), 1),
				new Chunk("WIKI", "wiki text 0", Map.of("source", "WIKI", "chunkIndex", 0), 0));
	}

	@Test
	void faqWithRestrictedVisibilityIsFilteredOut() {
		searchReturns(faq("RESTRICTED"), faq("PUBLIC"), faq("INTERNAL"));

		RetrievalResult result = service().retrieve("question");

		assertThat(result.chunks()).containsExactly(
				new Chunk("database", "faq PUBLIC",
						Map.of("source", "database", "collection", "faqs", "visibility", "PUBLIC", "chunkIndex", 0), 0),
				new Chunk("database", "faq INTERNAL",
						Map.of("source", "database", "collection", "faqs", "visibility", "INTERNAL", "chunkIndex", 0), 0));
	}

	@Test
	void restrictedCheckIgnoresCase() {
		searchReturns(faq("restricted"));

		assertThat(service().retrieve("question").chunks()).isEmpty();
	}

	@Test
	void onlyActiveAnnouncementsAreReturned() {
		Document current = announcement(daysFromNow(-1), daysFromNow(1));
		Document expired = announcement(daysFromNow(-10), daysFromNow(-1));
		Document upcoming = announcement(daysFromNow(1), daysFromNow(10));
		Document openEnded = announcement(daysFromNow(-1), "");
		searchReturns(current, expired, upcoming, openEnded);

		RetrievalResult result = service().retrieve("announcement");

		assertThat(result.chunks()).extracting(Chunk::content)
				.containsExactly(current.getText(), openEnded.getText());
	}

	@Test
	void announcementWithoutEffectiveFromIsExcluded() {
		Document noStart = new Document("no start",
				Map.of("source", "database", "collection", "announcements", "effectiveTo", daysFromNow(5), "chunkIndex", 0));
		searchReturns(noStart);

		assertThat(service().retrieve("announcement").chunks()).isEmpty();
	}

	@Test
	void releaseNotesAreAllReturned() {
		searchReturns(releaseNote("1.0"), releaseNote("2.0"));

		RetrievalResult result = service().retrieve("release");

		assertThat(result.chunks()).extracting(Chunk::content)
				.containsExactly("release 1.0", "release 2.0");
	}

	@Test
	void databaseChunksFromUnknownCollectionAreExcluded() {
		Document unknown = new Document("secret",
				Map.of("source", "database", "collection", "payroll", "chunkIndex", 0));
		searchReturns(unknown);

		assertThat(service().retrieve("salary").chunks()).isEmpty();
	}

	@Test
	void chunksFromUnknownSourceAreExcluded() {
		Document unknown = new Document("email body", Map.of("source", "EMAIL", "chunkIndex", 0));
		searchReturns(unknown);

		assertThat(service().retrieve("email").chunks()).isEmpty();
	}
}
