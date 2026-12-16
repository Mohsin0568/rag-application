package com.systa.rag.ingestion.wiki;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import com.systa.rag.ingestion.model.IngestedDocument;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

@ExtendWith(OutputCaptureExtension.class)
class WikiPageIngestionServiceTest {

	@TempDir
	Path tempDir;

	@Test
	void ingestAllWikiPagesReturnsOneDocumentPerMarkdownPageSortedByFileName() throws IOException {
		Files.writeString(tempDir.resolve("platform-overview.md"), "# Platform\nOverview text.");
		Files.writeString(tempDir.resolve("authentication-flow.md"), "# Authentication\nTokens are short-lived.");
		Files.writeString(tempDir.resolve("notes.txt"), "not markdown");

		List<IngestedDocument> documents = new WikiPageIngestionService(tempDir.toString()).ingestAllWikiPages();

		assertThat(documents).extracting(doc -> doc.metaData().get("fileName"))
				.containsExactly("authentication-flow.md", "platform-overview.md");
	}

	@Test
	void ingestedDocumentHasWikiSourceContentAndMetadata() throws IOException {
		Files.writeString(tempDir.resolve("api-guidelines.md"), "Use REST conventions.");

		IngestedDocument document = new WikiPageIngestionService(tempDir.toString()).ingestAllWikiPages().get(0);

		assertThat(document.source()).isEqualTo("WIKI");
		assertThat(document.content()).isEqualTo("Use REST conventions.");
		assertThat(document.metaData())
				.containsEntry("fileName", "api-guidelines.md")
				.containsEntry("fileSize", "Use REST conventions.".length());
	}

	@Test
	void preservesUtf8Content() throws IOException {
		Files.writeString(tempDir.resolve("unicode.md"), "Café — naïve résumé ✓");

		IngestedDocument document = new WikiPageIngestionService(tempDir.toString()).ingestAllWikiPages().get(0);

		assertThat(document.content()).isEqualTo("Café — naïve résumé ✓");
	}

	@Test
	void logsEachIngestedPage(CapturedOutput output) throws IOException {
		Files.writeString(tempDir.resolve("api-guidelines.md"), "Use REST conventions.");

		new WikiPageIngestionService(tempDir.toString()).ingestAllWikiPages();

		assertThat(output.getAll()).contains("WIKI document ingested with name api-guidelines.md");
	}

	@Test
	void emptyDirectoryReturnsEmptyList() throws IOException {
		assertThat(new WikiPageIngestionService(tempDir.toString()).ingestAllWikiPages()).isEmpty();
	}

	@Test
	void ingestWikiPageReturnsTheNamedPage() throws IOException {
		Files.writeString(tempDir.resolve("api-guidelines.md"), "Use REST conventions.");
		Files.writeString(tempDir.resolve("platform-overview.md"), "Platform overview.");

		List<IngestedDocument> documents = new WikiPageIngestionService(tempDir.toString())
				.ingestWikiPage("api-guidelines.md");

		assertThat(documents).hasSize(1);
		IngestedDocument document = documents.get(0);
		assertThat(document.source()).isEqualTo("WIKI");
		assertThat(document.content()).isEqualTo("Use REST conventions.");
		assertThat(document.metaData())
				.containsEntry("fileName", "api-guidelines.md")
				.containsEntry("fileSize", "Use REST conventions.".length());
	}

	@Test
	void ingestWikiPageFailsForPageThatDoesNotExist() {
		assertThatThrownBy(() -> new WikiPageIngestionService(tempDir.toString()).ingestWikiPage("missing.md"))
				.isInstanceOf(IllegalArgumentException.class)
				.hasMessage("Wiki page not found: missing.md");
	}

	@Test
	void ingestWikiPageRejectsFilesWithoutMarkdownExtension() throws IOException {
		Files.writeString(tempDir.resolve("notes.txt"), "not markdown");

		assertThatThrownBy(() -> new WikiPageIngestionService(tempDir.toString()).ingestWikiPage("notes.txt"))
				.isInstanceOf(IllegalArgumentException.class)
				.hasMessage("Wiki page not found: notes.txt");
	}

	@Test
	void ingestWikiPageRejectsPathsOutsideTheWikiDirectory() throws IOException {
		Path wikiDir = Files.createDirectory(tempDir.resolve("wiki"));
		Files.writeString(tempDir.resolve("secret.md"), "Outside the wiki directory");

		assertThatThrownBy(() -> new WikiPageIngestionService(wikiDir.toString()).ingestWikiPage("../secret.md"))
				.isInstanceOf(IllegalArgumentException.class)
				.hasMessage("Wiki page not found: ../secret.md");
	}

	@Test
	void ingestWikiPageRejectsBlankFileName() {
		assertThatThrownBy(() -> new WikiPageIngestionService(tempDir.toString()).ingestWikiPage(" "))
				.isInstanceOf(IllegalArgumentException.class)
				.hasMessage("Wiki page file name must not be blank");
	}

	@Test
	void missingDirectoryFailsWithClearMessage() {
		Path missing = tempDir.resolve("does-not-exist");

		assertThatThrownBy(() -> new WikiPageIngestionService(missing.toString()).ingestAllWikiPages())
				.isInstanceOf(IllegalStateException.class)
				.hasMessageContaining("Wiki directory not found");
	}

}
