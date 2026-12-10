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
import com.systa.rag.ingestion.db.entity.Announcement;
import com.systa.rag.ingestion.db.entity.Faq;
import com.systa.rag.ingestion.db.entity.ReleaseNote;
import com.systa.rag.ingestion.db.repository.AnnouncementRepository;
import com.systa.rag.ingestion.db.repository.FaqRepository;
import com.systa.rag.ingestion.db.repository.ReleaseNoteRepository;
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
	void readAndLogFaqsReturnsAllFaqs(CapturedOutput output) {
		Faq faq = new Faq(3, "How can I reset my VPN password?", "Use the IT portal.", "IT", "INTERNAL");
		when(faqRepository.findAll()).thenReturn(List.of(faq));

		List<Faq> result = service().readAndLogFaqs();

		assertThat(result).containsExactly(faq);
		assertThat(output.getAll())
				.contains("Collection 'faqs' contains 1 documents")
				.contains("[faqs] Faq[id=3, question=How can I reset my VPN password?");
		verifyNoInteractions(announcementRepository, releaseNoteRepository);
	}

	@Test
	void readAndLogAnnouncementsReturnsAllAnnouncements(CapturedOutput output) {
		Announcement announcement = new Announcement(4, "Scheduled Security Maintenance", "Some services may be unavailable.",
				"Security", Instant.parse("2024-04-10T00:00:00Z"), Instant.parse("2024-04-10T00:00:00Z"), "EMAIL");
		when(announcementRepository.findAll()).thenReturn(List.of(announcement));

		List<Announcement> result = service().readAndLogAnnouncements();

		assertThat(result).containsExactly(announcement);
		assertThat(output.getAll())
				.contains("Collection 'announcements' contains 1 documents")
				.contains("[announcements] Announcement[id=4, subject=Scheduled Security Maintenance");
		verifyNoInteractions(faqRepository, releaseNoteRepository);
	}

	@Test
	void readAndLogReleaseNotesReturnsAllReleaseNotes(CapturedOutput output) {
		ReleaseNote releaseNote = new ReleaseNote(2, "v2.2", "Enhanced role-based access control",
				"Finer-grained permissions.", Instant.parse("2024-02-10T00:00:00Z"));
		when(releaseNoteRepository.findAll()).thenReturn(List.of(releaseNote));

		List<ReleaseNote> result = service().readAndLogReleaseNotes();

		assertThat(result).containsExactly(releaseNote);
		assertThat(output.getAll())
				.contains("Collection 'release_notes' contains 1 documents")
				.contains("[release_notes] ReleaseNote[id=2, version=v2.2");
		verifyNoInteractions(announcementRepository, faqRepository);
	}

	@Test
	void emptyCollectionsReturnEmptyListsAndLogZeroCount(CapturedOutput output) {
		when(announcementRepository.findAll()).thenReturn(List.of());
		when(faqRepository.findAll()).thenReturn(List.of());
		when(releaseNoteRepository.findAll()).thenReturn(List.of());

		DatabaseIngestionService service = service();

		assertThat(service.readAndLogAnnouncements()).isEmpty();
		assertThat(service.readAndLogFaqs()).isEmpty();
		assertThat(service.readAndLogReleaseNotes()).isEmpty();
		assertThat(output.getAll())
				.contains("Collection 'announcements' contains 0 documents")
				.contains("Collection 'faqs' contains 0 documents")
				.contains("Collection 'release_notes' contains 0 documents");
	}

	@Test
	void propagatesRepositoryFailure() {
		when(faqRepository.findAll()).thenThrow(new DataAccessResourceFailureException("connection refused"));

		assertThatThrownBy(() -> service().readAndLogFaqs())
				.isInstanceOf(DataAccessResourceFailureException.class)
				.hasMessageContaining("connection refused");
	}

}
