package com.systa.rag.ingestion.db;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;

import com.systa.rag.ingestion.db.entity.Announcement;
import com.systa.rag.ingestion.db.entity.Faq;
import com.systa.rag.ingestion.db.entity.ReleaseNote;
import com.systa.rag.ingestion.db.repository.AnnouncementRepository;
import com.systa.rag.ingestion.db.repository.FaqRepository;
import com.systa.rag.ingestion.db.repository.ReleaseNoteRepository;
import com.systa.rag.ingestion.model.IngestedDocument;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.dao.DataAccessResourceFailureException;

@ExtendWith({ MockitoExtension.class, OutputCaptureExtension.class })
class DatabaseIngestionServiceTest {

	@Mock
	private AnnouncementRepository announcementRepository;

	@Mock
	private FaqRepository faqRepository;

	@Mock
	private ReleaseNoteRepository releaseNoteRepository;

	private DatabaseIngestionService service() {
		return new DatabaseIngestionService(announcementRepository, faqRepository, releaseNoteRepository);
	}

	@Test
	void ingestFaqsReturnsDocumentWithQuestionAnswerAndMetadata(CapturedOutput output) {
		Faq faq = new Faq(3, "How can I reset my VPN password?", "Use the IT portal.", "IT", "INTERNAL");
		when(faqRepository.findAll()).thenReturn(List.of(faq));

		List<IngestedDocument> documents = service().ingestFaqs();

		assertThat(documents).hasSize(1);
		IngestedDocument document = documents.get(0);
		assertThat(document.source()).isEqualTo("DB");
		assertThat(document.content())
				.contains("Question: How can I reset my VPN password?")
				.contains("Answer: Use the IT portal.");
		assertThat(document.metaData())
				.containsEntry("collection", "faqs")
				.containsEntry("id", 3)
				.containsEntry("department", "IT")
				.containsEntry("visibility", "INTERNAL");
		assertThat(output.getAll()).contains("Ingesting collection 'faqs' with size 1");
		verifyNoInteractions(announcementRepository, releaseNoteRepository);
	}

	@Test
	void ingestAnnouncementsReturnsDocumentWithSubjectBodyAndMetadata() {
		Announcement announcement = new Announcement(4, "Scheduled Security Maintenance",
				"Some services may be unavailable.", "Security",
				Instant.parse("2024-04-10T00:00:00Z"), Instant.parse("2024-04-10T00:00:00Z"), "EMAIL");
		when(announcementRepository.findAll()).thenReturn(List.of(announcement));

		List<IngestedDocument> documents = service().ingestAnnouncements();

		assertThat(documents).hasSize(1);
		IngestedDocument document = documents.get(0);
		assertThat(document.source()).isEqualTo("DB");
		assertThat(document.content())
				.contains("Subject: Scheduled Security Maintenance")
				.contains("Some services may be unavailable.");
		assertThat(document.metaData())
				.containsEntry("collection", "announcements")
				.containsEntry("id", 4)
				.containsEntry("category", "Security")
				.containsEntry("effectiveFrom", Instant.parse("2024-04-10T00:00:00Z"))
				.containsEntry("effectiveTo", Instant.parse("2024-04-10T00:00:00Z"))
				.containsEntry("sourceType", "EMAIL");
		verifyNoInteractions(faqRepository, releaseNoteRepository);
	}

	@Test
	void ingestAnnouncementWithoutEffectiveToIngestsSuccessfully() {
		Announcement announcement = new Announcement(2, "Revised Work From Home Policy",
				"Employees may work remotely up to three days per week.", "HR",
				Instant.parse("2024-04-01T00:00:00Z"), null, "EMAIL");
		when(announcementRepository.findAll()).thenReturn(List.of(announcement));

		List<IngestedDocument> documents = service().ingestAnnouncements();

		assertThat(documents).hasSize(1);
		assertThat(documents.get(0).metaData()).containsEntry("collection", "announcements");
	}

	@Test
	void ingestReleaseNotesReturnsDocumentWithVersionSummaryDetailsAndMetadata(CapturedOutput output) {
		ReleaseNote releaseNote = new ReleaseNote(2, "v2.2", "Enhanced role-based access control",
				"Finer-grained permissions.", Instant.parse("2024-02-10T00:00:00Z"));
		when(releaseNoteRepository.findAll()).thenReturn(List.of(releaseNote));

		List<IngestedDocument> documents = service().ingestReleaseNotes();

		assertThat(documents).hasSize(1);
		IngestedDocument document = documents.get(0);
		assertThat(document.source()).isEqualTo("DB");
		assertThat(document.content())
				.contains("Version: v2.2")
				.contains("Summary: Enhanced role-based access control")
				.contains("Details: Finer-grained permissions.");
		assertThat(document.metaData())
				.containsEntry("collection", "release_notes")
				.containsEntry("id", 2)
				.containsEntry("version", "v2.2")
				.containsEntry("releasedDate", Instant.parse("2024-02-10T00:00:00Z"));
		assertThat(output.getAll()).contains("Ingesting collection 'release_notes' with size 1");
		verifyNoInteractions(announcementRepository, faqRepository);
	}

	@Test
	void ingestAllCollectionsCombinesDocumentsFromAllThreeCollections() {
		when(announcementRepository.findAll()).thenReturn(List.of(
				new Announcement(1, "Subject", "Body", "HR", Instant.parse("2024-01-01T00:00:00Z"),
						Instant.parse("2024-12-31T00:00:00Z"), "EMAIL")));
		when(faqRepository.findAll()).thenReturn(List.of(
				new Faq(1, "Q?", "A.", "HR", "INTERNAL"),
				new Faq(2, "Q2?", "A2.", "IT", "INTERNAL")));
		when(releaseNoteRepository.findAll()).thenReturn(List.of(
				new ReleaseNote(1, "v2.1", "Summary", "Details", Instant.parse("2024-01-15T00:00:00Z"))));

		List<IngestedDocument> documents = service().ingestAllCollections();

		assertThat(documents).hasSize(4);
		assertThat(documents).extracting(doc -> doc.metaData().get("collection"))
				.containsExactly("announcements", "faqs", "faqs", "release_notes");
		verify(announcementRepository).findAll();
		verify(faqRepository).findAll();
		verify(releaseNoteRepository).findAll();
	}

	@Test
	void emptyCollectionsReturnEmptyLists() {
		when(announcementRepository.findAll()).thenReturn(List.of());
		when(faqRepository.findAll()).thenReturn(List.of());
		when(releaseNoteRepository.findAll()).thenReturn(List.of());

		DatabaseIngestionService service = service();

		assertThat(service.ingestAnnouncements()).isEmpty();
		assertThat(service.ingestFaqs()).isEmpty();
		assertThat(service.ingestReleaseNotes()).isEmpty();
		assertThat(service.ingestAllCollections()).isEmpty();
	}

	@Test
	void propagatesRepositoryFailure() {
		when(faqRepository.findAll()).thenThrow(new DataAccessResourceFailureException("connection refused"));

		assertThatThrownBy(() -> service().ingestFaqs())
				.isInstanceOf(DataAccessResourceFailureException.class)
				.hasMessageContaining("connection refused");
	}

}
