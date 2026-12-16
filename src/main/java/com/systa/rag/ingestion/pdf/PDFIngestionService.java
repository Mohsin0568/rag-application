package com.systa.rag.ingestion.pdf;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.stream.Stream;

import com.systa.rag.ingestion.model.IngestedDocument;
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
	 * Reads every PDF in the configured directory, and adds it to the ingestion list
	 */
	public List<IngestedDocument> ingestAllPdfs() throws IOException {
		if (!Files.isDirectory(pdfDirectory)) {
			throw new IllegalStateException("PDF directory not found: " + pdfDirectory.toAbsolutePath());
		}

		final List<IngestedDocument> ingestedDocuments = new ArrayList<>();

		final List<Path> pdfFiles;
		try (Stream<Path> files = Files.list(pdfDirectory)) {
			pdfFiles = files
					.filter(Files::isRegularFile)
					.filter(path -> path.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".pdf"))
					.sorted()
					.toList();
		}

		for (Path pdfFile : pdfFiles) {
			ingestedDocuments.add(toIngestedDocument(pdfFile));
		}
		return ingestedDocuments;
	}

	/**
	 * Reads a single PDF from the configured directory by file name.
	 *
	 * @throws IllegalArgumentException if the name is blank, escapes the PDF directory,
	 *                                  or does not match a regular file in it
	 */
	public List<IngestedDocument> ingestPdf(final String fileName) throws IOException {
		if (fileName == null || fileName.isBlank()) {
			throw new IllegalArgumentException("PDF file name must not be blank");
		}

		final Path directory = pdfDirectory.toAbsolutePath().normalize();
		final Path pdfFile = directory.resolve(fileName).normalize();
		if (!fileName.toLowerCase(Locale.ROOT).endsWith(".pdf")
				|| !pdfFile.startsWith(directory)
				|| !Files.isRegularFile(pdfFile)) {
			throw new IllegalArgumentException("PDF file not found: " + fileName);
		}
		return List.of(toIngestedDocument(pdfFile));
	}

	private IngestedDocument toIngestedDocument(final Path pdfFile) throws IOException {
		final String text = extractText(pdfFile);
		final String fileName = pdfFile.getFileName().toString();
		log.info("Ingested pdf file with name {} and size {}", fileName, text.length());
		return new IngestedDocument(
				"PDF",
				text,
				Map.of("fileName", fileName, "fileSize", text.length(), "identity", "PDF#"+fileName)
		);
	}

	private String extractText(final Path pdfFile) throws IOException {
		try (PDDocument document = Loader.loadPDF(pdfFile.toFile())) {
			return new PDFTextStripper().getText(document);
		}
	}

}
