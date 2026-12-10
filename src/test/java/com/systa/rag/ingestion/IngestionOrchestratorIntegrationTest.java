package com.systa.rag.ingestion;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

import com.systa.rag.ingestion.model.IngestedDocument;
import com.systa.rag.testsupport.EmbeddedMongoTestSupport;
import org.bson.Document;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/**
 * End-to-end run of the orchestrator with no mocks: PDFs and wiki pages come from copied
 * folders on the test classpath, and the database documents come from an embedded MongoDB
 * seeded with the data/mongo collections.
 */
@SpringBootTest(properties = "spring.ai.openai.api-key=test-dummy-key")
class IngestionOrchestratorIntegrationTest extends EmbeddedMongoTestSupport {

	private static final List<String> COLLECTIONS = List.of("announcements", "faqs", "release_notes");

	@Autowired
	private IngestionOrchestrator orchestrator;

	@Autowired
	private MongoTemplate mongoTemplate;

	@DynamicPropertySource
	static void ingestionDirectories(DynamicPropertyRegistry registry) {
		registry.add("app.ingestion.pdf-directory", () -> classpathDirectory("data/pdfs"));
		registry.add("app.ingestion.wiki-directory", () -> classpathDirectory("data/wiki"));
	}

	@BeforeEach
	void seedMongoCollections() throws IOException {
		for (String collection : COLLECTIONS) {
			mongoTemplate.dropCollection(collection);
			List<Document> documents = readSeedDocuments(collection);
			mongoTemplate.insert(documents, collection);
		}
	}

	@Test
	void ingestAllReturnsPdfWikiAndDatabaseDocumentsInOrder() throws IOException {
		List<IngestedDocument> documents = orchestrator.ingestAll();

		assertThat(documents).hasSize(34);
		assertThat(documents.subList(0, 5)).allMatch(doc -> "PDF".equals(doc.source()));
		assertThat(documents.subList(5, 11)).allMatch(doc -> "WIKI".equals(doc.source()));
		assertThat(documents.subList(11, 34)).allMatch(doc -> "DB".equals(doc.source()));
	}

	@Test
	void pdfDocumentsComeFromTheCopiedPdfFolder() throws IOException {
		List<IngestedDocument> pdfs = orchestrator.ingestAll().subList(0, 5);

		assertThat(pdfs).extracting(doc -> doc.metaData().get("fileName"))
				.containsExactly("Data_Privacy_Guidelines.pdf", "Employee_Onboarding_Guide.pdf",
						"HR_Leave_Policy.pdf", "IT_Access_Control_Policy.pdf", "Information_Security_Policy.pdf");
		assertThat(pdfs).allSatisfy(doc -> assertThat(doc.content()).isNotBlank());
	}

	@Test
	void wikiDocumentsComeFromTheCopiedWikiFolder() throws IOException {
		List<IngestedDocument> wikis = orchestrator.ingestAll().subList(5, 11);

		assertThat(wikis).extracting(doc -> doc.metaData().get("fileName"))
				.containsExactly("api-guidelines.md", "authentication-flow.md", "authorization-model.md",
						"deployment-architecture.md", "platform-overview.md", "troubleshooting-common-issues.md");
		assertThat(wikis).allSatisfy(doc -> assertThat(doc.content()).isNotBlank());
	}

	@Test
	void databaseDocumentsComeFromTheSeededCollections() throws IOException {
		List<IngestedDocument> databaseDocuments = orchestrator.ingestAll().subList(11, 34);

		assertThat(databaseDocuments).extracting(doc -> doc.metaData().get("collection"))
				.contains("announcements", "faqs", "release_notes");
		assertThat(databaseDocuments).filteredOn(doc -> "faqs".equals(doc.metaData().get("collection")))
				.hasSize(10);
		assertThat(databaseDocuments).filteredOn(doc -> "announcements".equals(doc.metaData().get("collection")))
				.hasSize(6);
		assertThat(databaseDocuments).filteredOn(doc -> "release_notes".equals(doc.metaData().get("collection")))
				.hasSize(7);
		assertThat(databaseDocuments).anySatisfy(doc -> assertThat(doc.content())
				.contains("Question: How many paid leave days do employees get per year?")
				.contains("Answer: Employees are entitled to 24 days of paid leave per calendar year."));
	}

	private List<Document> readSeedDocuments(String collection) throws IOException {
		String json;
		try (InputStream input = new ClassPathResource("data/mongo/" + collection + ".json").getInputStream()) {
			json = new String(input.readAllBytes(), StandardCharsets.UTF_8);
		}
		return Document.parse("{\"documents\":" + json + "}").getList("documents", Document.class);
	}

	private static String classpathDirectory(String path) {
		try {
			return new ClassPathResource(path).getFile().getAbsolutePath();
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

}
