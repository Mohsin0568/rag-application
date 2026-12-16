package com.systa.rag.ingestion;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import com.systa.rag.ingestion.db.DatabaseIngestionService;
import com.systa.rag.ingestion.model.IngestedDocument;
import com.systa.rag.ingestion.pdf.PDFIngestionService;
import com.systa.rag.ingestion.wiki.WikiPageIngestionService;
import com.systa.rag.lifecycle.model.KnowledgeRequest;
import com.systa.rag.lifecycle.model.SourceType;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class IngestionOrchestrator {

	private final PDFIngestionService pdfIngestionService;
	private final WikiPageIngestionService wikiPageIngestionService;
	private final DatabaseIngestionService databaseIngestionService;

	public IngestionOrchestrator(final PDFIngestionService pdfIngestionService,
			final WikiPageIngestionService wikiPageIngestionService,
			final DatabaseIngestionService databaseIngestionService) {
		this.pdfIngestionService = pdfIngestionService;
		this.wikiPageIngestionService = wikiPageIngestionService;
		this.databaseIngestionService = databaseIngestionService;
	}

	public List<IngestedDocument> ingest(final KnowledgeRequest request) throws Exception{
		final SourceType source = request.sourceType();
		if(source.equals(SourceType.WIKI)){
			return wikiPageIngestionService.ingestWikiPage(request.name());
		}
		else if (source.equals(SourceType.PDF)){
			return pdfIngestionService.ingestPdf(request.name());
		}
		else if (source.equals(SourceType.DATABASE)){
			return databaseIngestionService.ingestCollection(request.name());
		}
		return List.of();
	}

	/**
	 * Runs every ingestion service (PDFs, wiki pages, database collections) and returns
	 * all ingested documents in a single list, in that order.
	 */
	public List<IngestedDocument> ingestAll() throws IOException {
		final List<IngestedDocument> allDocuments = new ArrayList<>();

		final List<IngestedDocument> pdfDocuments = pdfIngestionService.ingestAllPdfs();
		log.info("PDF ingestion produced {} documents", pdfDocuments.size());
		allDocuments.addAll(pdfDocuments);

		final List<IngestedDocument> wikiDocuments = wikiPageIngestionService.ingestAllWikiPages();
		log.info("Wiki ingestion produced {} documents", wikiDocuments.size());
		allDocuments.addAll(wikiDocuments);

		final List<IngestedDocument> databaseDocuments = databaseIngestionService.ingestAllCollections();
		log.info("Database ingestion produced {} documents", databaseDocuments.size());
		allDocuments.addAll(databaseDocuments);

		log.info("Total ingested documents: {}", allDocuments.size());
		return allDocuments;
	}

}
