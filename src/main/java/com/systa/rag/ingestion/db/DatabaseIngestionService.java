package com.systa.rag.ingestion.db;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.systa.rag.ingestion.db.entity.Announcement;
import com.systa.rag.ingestion.db.entity.Faq;
import com.systa.rag.ingestion.db.entity.ReleaseNote;
import com.systa.rag.ingestion.db.repository.AnnouncementRepository;
import com.systa.rag.ingestion.db.repository.FaqRepository;
import com.systa.rag.ingestion.db.repository.ReleaseNoteRepository;
import com.systa.rag.ingestion.model.IngestedDocument;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class DatabaseIngestionService {

	private final AnnouncementRepository announcementRepository;
	private final FaqRepository faqRepository;
	private final ReleaseNoteRepository releaseNoteRepository;
	private static final String COLLECTION = "collection";

	public DatabaseIngestionService(final AnnouncementRepository announcementRepository,
			final FaqRepository faqRepository,
			final ReleaseNoteRepository releaseNoteRepository) {
		this.announcementRepository = announcementRepository;
		this.faqRepository = faqRepository;
		this.releaseNoteRepository = releaseNoteRepository;
	}

	public List<IngestedDocument> ingestCollection(final String collectionName){
		if("announcements".equals(collectionName)){
			return ingestAnnouncements();
		}
		else if ("faqs".equals(collectionName)){
			return ingestFaqs();
		}
		else if ("release_notes".equals(collectionName)){
			return ingestReleaseNotes();
		}
		return List.of();
	}

	public List<IngestedDocument> ingestAllCollections(){
		final List<IngestedDocument> ingestedDocuments = new ArrayList<>();
		ingestedDocuments.addAll(ingestAnnouncements());
		ingestedDocuments.addAll(ingestFaqs());
		ingestedDocuments.addAll(ingestReleaseNotes());
		return ingestedDocuments;
	}

	/** Reads all documents from the announcements collection and adds it to ingestion list */
	public List<IngestedDocument> ingestAnnouncements() {
		final List<Announcement> announcements = announcementRepository.findAll();
		final List<IngestedDocument> ingestedDocuments = new ArrayList<>();
		log.info("Ingesting collection 'announcements' with size {}", announcements.size());
		announcements.forEach(announcement -> {
			final String content = "Subject: " + announcement.subject() + "\n" + announcement.body();
			ingestedDocuments.add(
			    new IngestedDocument("DB",
			        content,
					Map.of(COLLECTION, "announcements",
							"id", announcement.id(),
							"category", announcement.category(),
							"effectiveFrom", announcement.effectiveFrom(),
							"effectiveTo", announcement.effectiveTo() == null ? "": announcement.effectiveTo(),
							"sourceType", announcement.sourceType(),
							"identity", "DB#announcements")
			));
		});
		return ingestedDocuments;
	}

	/** Reads all documents from the faqs collection and adds it to ingestion list */
	public List<IngestedDocument> ingestFaqs() {
		final List<Faq> faqs = faqRepository.findAll();
		final List<IngestedDocument> ingestedDocuments = new ArrayList<>();
		log.info("Ingesting collection 'faqs' with size {}", faqs.size());
		faqs.forEach(faq -> {
			final String content = "Question: " + faq.question() + "\n" +
					"Answer: " + faq.answer();
			final IngestedDocument ingestedDocument = new IngestedDocument(
					"DB",
					content,
					Map.of(COLLECTION, "faqs",
							"id", faq.id(),
							"department", faq.department() == null ? "": faq.department(),
							"visibility", faq.visibility(),
							"identity", "DB#faqs")
			);
			ingestedDocuments.add(ingestedDocument);
		});
		return ingestedDocuments;
	}

	/** Reads all documents from the release_notes collection and adds it to ingestion list */
	public List<IngestedDocument> ingestReleaseNotes() {
		final List<ReleaseNote> releaseNotes = releaseNoteRepository.findAll();
		final List<IngestedDocument> ingestedDocuments = new ArrayList<>();
		log.info("Ingesting collection 'release_notes' with size {}", releaseNotes.size());
		releaseNotes.forEach(releaseNote -> {
			final String content = "Version: " + releaseNote.version() + "\n" +
					"Summary: " + releaseNote.summary() + "\n" +
					"Details: " + releaseNote.details();

			final IngestedDocument ingestedDocument = new IngestedDocument(
					"DB",
					content,
					Map.of(COLLECTION, "release_notes",
							"id", releaseNote.id(),
							"version", releaseNote.version(),
							"releasedDate", releaseNote.releaseDate(),
							"identity", "DB#release_notes")
			);

			ingestedDocuments.add(ingestedDocument);
		});
		return ingestedDocuments;
	}

}
