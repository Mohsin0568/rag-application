package com.systa.rag.ingestion.pdf;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;

import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class PDFIngestionService {

	private final Path pdfDirectory;

	public PDFIngestionService(@Value("${app.ingestion.pdf-directory:data/pdfs}") final String pdfDirectory) {
		this.pdfDirectory = Path.of(pdfDirectory);
	}

	/**
	 * Reads every PDF in the configured directory, logs its text, and returns the text keyed by file name.
	 */
	public Map<String, String> readAllPdfs() throws IOException {
		if (!Files.isDirectory(pdfDirectory)) {
			throw new IllegalStateException("PDF directory not found: " + pdfDirectory.toAbsolutePath());
		}

		final List<Path> pdfFiles;
		try (Stream<Path> files = Files.list(pdfDirectory)) {
			pdfFiles = files
					.filter(Files::isRegularFile)
					.filter(path -> path.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".pdf"))
					.sorted()
					.toList();
		}

		final Map<String, String> contents = new LinkedHashMap<>();
		for (Path pdfFile : pdfFiles) {
			final String text = extractText(pdfFile);
			final String fileName = pdfFile.getFileName().toString();
			log.info("Contents of PDF '{}' ({} characters):\n{}", fileName, text.length(), text);
			contents.put(fileName, text);
		}
		return contents;
	}

	private String extractText(Path pdfFile) throws IOException {
		try (PDDocument document = Loader.loadPDF(pdfFile.toFile())) {
			return new PDFTextStripper().getText(document);
		}
	}

}
