package com.systa.rag.ingestion.pdf;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import com.systa.rag.ingestion.model.IngestedDocument;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

@ExtendWith(OutputCaptureExtension.class)
class PDFIngestionServiceTest {

	@TempDir
	Path tempDir;

	@Test
	void ingestAllPdfsReturnsOneDocumentPerPdfSortedByFileName() throws IOException {
		createPdf(tempDir.resolve("policy.pdf"), "Leave policy text");
		createPdf(tempDir.resolve("guide.pdf"), "Onboarding guide text");
		Files.writeString(tempDir.resolve("notes.txt"), "not a pdf");

		List<IngestedDocument> documents = new PDFIngestionService(tempDir.toString()).ingestAllPdfs();

		assertThat(documents).hasSize(2);
		assertThat(documents).extracting(IngestedDocument::metaData)
				.extracting(metaData -> metaData.get("fileName"))
				.containsExactly("guide.pdf", "policy.pdf");
	}

	@Test
	void ingestedDocumentHasPdfSourceExtractedTextAndMetadata() throws IOException {
		createPdf(tempDir.resolve("policy.pdf"), "Leave policy text");

		IngestedDocument document = new PDFIngestionService(tempDir.toString()).ingestAllPdfs().get(0);

		assertThat(document.source()).isEqualTo("PDF");
		assertThat(document.content()).contains("Leave policy text");
		assertThat(document.metaData())
				.containsEntry("fileName", "policy.pdf")
				.containsEntry("fileSize", document.content().length());
	}

	@Test
	void logsEachIngestedPdf(CapturedOutput output) throws IOException {
		createPdf(tempDir.resolve("policy.pdf"), "Leave policy text");

		new PDFIngestionService(tempDir.toString()).ingestAllPdfs();

		assertThat(output.getAll()).contains("Ingested pdf file with name policy.pdf");
	}

	@Test
	void emptyDirectoryReturnsEmptyList() throws IOException {
		assertThat(new PDFIngestionService(tempDir.toString()).ingestAllPdfs()).isEmpty();
	}

	@Test
	void missingDirectoryFailsWithClearMessage() {
		Path missing = tempDir.resolve("does-not-exist");

		assertThatThrownBy(() -> new PDFIngestionService(missing.toString()).ingestAllPdfs())
				.isInstanceOf(IllegalStateException.class)
				.hasMessageContaining("PDF directory not found");
	}

	private static void createPdf(Path path, String text) throws IOException {
		try (PDDocument document = new PDDocument()) {
			PDPage page = new PDPage();
			document.addPage(page);
			try (PDPageContentStream content = new PDPageContentStream(document, page)) {
				content.beginText();
				content.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 12);
				content.newLineAtOffset(50, 700);
				content.showText(text);
				content.endText();
			}
			document.save(path.toFile());
		}
	}

}
