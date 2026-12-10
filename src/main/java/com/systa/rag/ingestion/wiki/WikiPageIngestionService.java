package com.systa.rag.ingestion.wiki;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;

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
	 * Reads every Markdown (.md) page in the configured directory, logs its content, and returns the content keyed by file name.
	 */
	public Map<String, String> readAllWikiPages() throws IOException {
		if (!Files.isDirectory(wikiDirectory)) {
			throw new IllegalStateException("Wiki directory not found: " + wikiDirectory.toAbsolutePath());
		}

		final List<Path> pageFiles;
		try (Stream<Path> files = Files.list(wikiDirectory)) {
			pageFiles = files
					.filter(Files::isRegularFile)
					.filter(path -> path.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".md"))
					.sorted()
					.toList();
		}

		final Map<String, String> contents = new LinkedHashMap<>();
		for (Path pageFile : pageFiles) {
			final String content = Files.readString(pageFile, StandardCharsets.UTF_8);
			final String fileName = pageFile.getFileName().toString();
			log.info("Contents of wiki page '{}' ({} characters):\n{}", fileName, content.length(), content);
			contents.put(fileName, content);
		}
		return contents;
	}

}
