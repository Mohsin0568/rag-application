package com.systa.rag.ingestion.wiki;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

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
	void readsEveryMarkdownPageAndIgnoresOtherFiles() throws IOException {
		Files.writeString(tempDir.resolve("authentication-flow.md"), "# Authentication\nTokens are short-lived.");
		Files.writeString(tempDir.resolve("platform-overview.md"), "# Platform\nOverview text.");
		Files.writeString(tempDir.resolve("notes.txt"), "not markdown");

		Map<String, String> contents = new WikiPageIngestionService(tempDir.toString()).readAllWikiPages();

		assertThat(contents).containsOnlyKeys("authentication-flow.md", "platform-overview.md");
		assertThat(contents.get("authentication-flow.md")).contains("Tokens are short-lived.");
		assertThat(contents.get("platform-overview.md")).contains("Overview text.");
	}

	@Test
	void preservesUtf8Content() throws IOException {
		Files.writeString(tempDir.resolve("unicode.md"), "Café — naïve résumé ✓");

		Map<String, String> contents = new WikiPageIngestionService(tempDir.toString()).readAllWikiPages();

		assertThat(contents.get("unicode.md")).isEqualTo("Café — naïve résumé ✓");
	}

	@Test
	void logsTheContentsOfEachPage(CapturedOutput output) throws IOException {
		Files.writeString(tempDir.resolve("api-guidelines.md"), "Use REST conventions.");

		new WikiPageIngestionService(tempDir.toString()).readAllWikiPages();

		assertThat(output.getAll()).contains("Contents of wiki page 'api-guidelines.md'").contains("Use REST conventions.");
	}

	@Test
	void emptyDirectoryReturnsEmptyMap() throws IOException {
		Map<String, String> contents = new WikiPageIngestionService(tempDir.toString()).readAllWikiPages();

		assertThat(contents).isEmpty();
	}

	@Test
	void missingDirectoryFailsWithClearMessage() {
		Path missing = tempDir.resolve("does-not-exist");

		assertThatThrownBy(() -> new WikiPageIngestionService(missing.toString()).readAllWikiPages())
				.isInstanceOf(IllegalStateException.class)
				.hasMessageContaining("Wiki directory not found");
	}

}
