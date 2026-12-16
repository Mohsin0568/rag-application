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
			ingestedDocuments.add(toIngestedDocument(pageFile));
		}
		return ingestedDocuments;
	}

	/**
	 * Reads a single Markdown (.md) page from the configured directory by file name.
	 *
	 * @throws IllegalArgumentException if the name is blank, is not a .md file, escapes the wiki directory,
	 *                                  or does not match a regular file in it
	 */
	public List<IngestedDocument> ingestWikiPage(final String fileName) throws IOException {
		if (fileName == null || fileName.isBlank()) {
			throw new IllegalArgumentException("Wiki page file name must not be blank");
		}

		final Path directory = wikiDirectory.toAbsolutePath().normalize();
		final Path pageFile = directory.resolve(fileName).normalize();
		if (!fileName.toLowerCase(Locale.ROOT).endsWith(".md")
				|| !pageFile.startsWith(directory)
				|| !Files.isRegularFile(pageFile)) {
			throw new IllegalArgumentException("Wiki page not found: " + fileName);
		}
		return List.of(toIngestedDocument(pageFile));
	}

	private IngestedDocument toIngestedDocument(final Path pageFile) throws IOException {
		final String content = Files.readString(pageFile, StandardCharsets.UTF_8);
		final String fileName = pageFile.getFileName().toString();
		log.info("WIKI document ingested with name {} and size {}", fileName, content.length());
		return new IngestedDocument(
				"WIKI",
				content,
				Map.of("fileName", fileName, "fileSize", content.length(), "identity", "WIKI#"+fileName)
		);
	}

}
