package com.systa.rag.ingestion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.util.List;
import java.util.Map;

import com.systa.rag.ingestion.db.DatabaseIngestionService;
import com.systa.rag.ingestion.model.IngestedDocument;
import com.systa.rag.ingestion.pdf.PDFIngestionService;
import com.systa.rag.ingestion.wiki.WikiPageIngestionService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class IngestionOrchestratorTest {

	@Mock
	private PDFIngestionService pdfIngestionService;

	@Mock
	private WikiPageIngestionService wikiPageIngestionService;

	@Mock
	private DatabaseIngestionService databaseIngestionService;

	private IngestionOrchestrator orchestrator() {
		return new IngestionOrchestrator(pdfIngestionService, wikiPageIngestionService, databaseIngestionService);
	}

	private static IngestedDocument document(String source, String content) {
		return new IngestedDocument(source, content, Map.of());
	}

	@Test
	void ingestAllCombinesDocumentsFromAllServicesInOrder() throws IOException {
		IngestedDocument pdf = document("PDF", "pdf text");
		IngestedDocument wiki = document("WIKI", "wiki text");
		IngestedDocument db = document("DB", "db text");
		when(pdfIngestionService.ingestAllPdfs()).thenReturn(List.of(pdf));
		when(wikiPageIngestionService.ingestAllWikiPages()).thenReturn(List.of(wiki));
		when(databaseIngestionService.ingestAllCollections()).thenReturn(List.of(db));

		List<IngestedDocument> result = orchestrator().ingestAll();

		assertThat(result).containsExactly(pdf, wiki, db);
		InOrder order = inOrder(pdfIngestionService, wikiPageIngestionService, databaseIngestionService);
		order.verify(pdfIngestionService).ingestAllPdfs();
		order.verify(wikiPageIngestionService).ingestAllWikiPages();
		order.verify(databaseIngestionService).ingestAllCollections();
	}

	@Test
	void ingestAllKeepsAllDocumentsWhenServicesReturnMany() throws IOException {
		List<IngestedDocument> pdfs = List.of(document("PDF", "a"), document("PDF", "b"));
		List<IngestedDocument> wikis = List.of(document("WIKI", "c"));
		List<IngestedDocument> dbs = List.of(document("DB", "d"), document("DB", "e"), document("DB", "f"));
		when(pdfIngestionService.ingestAllPdfs()).thenReturn(pdfs);
		when(wikiPageIngestionService.ingestAllWikiPages()).thenReturn(wikis);
		when(databaseIngestionService.ingestAllCollections()).thenReturn(dbs);

		List<IngestedDocument> result = orchestrator().ingestAll();

		assertThat(result).hasSize(6);
		assertThat(result).extracting(IngestedDocument::source)
				.containsExactly("PDF", "PDF", "WIKI", "DB", "DB", "DB");
	}

	@Test
	void ingestAllReturnsEmptyListWhenAllServicesAreEmpty() throws IOException {
		when(pdfIngestionService.ingestAllPdfs()).thenReturn(List.of());
		when(wikiPageIngestionService.ingestAllWikiPages()).thenReturn(List.of());
		when(databaseIngestionService.ingestAllCollections()).thenReturn(List.of());

		assertThat(orchestrator().ingestAll()).isEmpty();
	}

	@Test
	void ingestAllDoesNotCallOtherServicesWhenPdfIngestionFails() throws IOException {
		when(pdfIngestionService.ingestAllPdfs()).thenThrow(new IOException("disk error"));

		assertThatThrownBy(() -> orchestrator().ingestAll())
				.isInstanceOf(IOException.class)
				.hasMessage("disk error");
		verifyNoInteractions(wikiPageIngestionService, databaseIngestionService);
	}

	@Test
	void ingestAllPropagatesDatabaseFailure() throws IOException {
		when(pdfIngestionService.ingestAllPdfs()).thenReturn(List.of());
		when(wikiPageIngestionService.ingestAllWikiPages()).thenReturn(List.of());
		when(databaseIngestionService.ingestAllCollections())
				.thenThrow(new IllegalStateException("database unavailable"));

		assertThatThrownBy(() -> orchestrator().ingestAll())
				.isInstanceOf(IllegalStateException.class)
				.hasMessage("database unavailable");
		verify(databaseIngestionService).ingestAllCollections();
	}

}
