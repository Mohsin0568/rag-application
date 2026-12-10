package com.systa.rag.ingestion.db;

import java.util.List;

import com.systa.rag.ingestion.db.entity.Announcement;
import com.systa.rag.ingestion.db.entity.Faq;
import com.systa.rag.ingestion.db.entity.ReleaseNote;
import com.systa.rag.ingestion.db.repository.AnnouncementRepository;
import com.systa.rag.ingestion.db.repository.FaqRepository;
import com.systa.rag.ingestion.db.repository.ReleaseNoteRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class DatabaseIngestionService {

	private final AnnouncementRepository announcementRepository;
	private final FaqRepository faqRepository;
	private final ReleaseNoteRepository releaseNoteRepository;

	public DatabaseIngestionService(final AnnouncementRepository announcementRepository,
			final FaqRepository faqRepository,
			final ReleaseNoteRepository releaseNoteRepository) {
		this.announcementRepository = announcementRepository;
		this.faqRepository = faqRepository;
		this.releaseNoteRepository = releaseNoteRepository;
	}

	/** Reads all documents from the announcements collection and logs each one. */
	public List<Announcement> readAndLogAnnouncements() {
		final List<Announcement> announcements = announcementRepository.findAll();
		log.info("Collection 'announcements' contains {} documents", announcements.size());
		announcements.forEach(announcement -> log.info("[announcements] {}", announcement));
		return announcements;
	}

	/** Reads all documents from the faqs collection and logs each one. */
	public List<Faq> readAndLogFaqs() {
		final List<Faq> faqs = faqRepository.findAll();
		log.info("Collection 'faqs' contains {} documents", faqs.size());
		faqs.forEach(faq -> log.info("[faqs] {}", faq));
		return faqs;
	}

	/** Reads all documents from the release_notes collection and logs each one. */
	public List<ReleaseNote> readAndLogReleaseNotes() {
		final List<ReleaseNote> releaseNotes = releaseNoteRepository.findAll();
		log.info("Collection 'release_notes' contains {} documents", releaseNotes.size());
		releaseNotes.forEach(releaseNote -> log.info("[release_notes] {}", releaseNote));
		return releaseNotes;
	}

}
