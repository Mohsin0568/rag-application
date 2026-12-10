package com.systa.rag.ingestion.wiki;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.stream.Stream;

import com.systa.rag.ingestion.model.IngestedDocument;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class WikiPageIngestionService {

	private final Path wikiDirectory;

	public WikiPageIngestionService(@Value("${app.ingestion.wiki-directory:data/wiki}") final String wikiDirectory) {
		this.wikiDirectory = Path.of(wikiDirectory);
	}

	/**
	 * Reads every Markdown (.md) page in the configured directory, and adds it to the ingestion list.
	 */
	public List<IngestedDocument> ingestAllWikiPages() throws IOException {
		if (!Files.isDirectory(wikiDirectory)) {
			throw new IllegalStateException("Wiki directory not found: " + wikiDirectory.toAbsolutePath());
		}

		final List<IngestedDocument> ingestedDocuments = new ArrayList<>();

		final List<Path> pageFiles;
		try (Stream<Path> files = Files.list(wikiDirectory)) {
			pageFiles = files
					.filter(Files::isRegularFile)
					.filter(path -> path.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".md"))
					.sorted()
					.toList();
		}

		for (Path pageFile : pageFiles) {
			final String content = Files.readString(pageFile, StandardCharsets.UTF_8);
			final String fileName = pageFile.getFileName().toString();
			ingestedDocuments.add(new IngestedDocument(
				"WIKI",
				content,
				Map.of("fileName", fileName, "fileSize", content.length())
			));
			log.info("WIKI document ingested with name {} and size {}", fileName, content.length());
		}
		return ingestedDocuments;
	}

}
