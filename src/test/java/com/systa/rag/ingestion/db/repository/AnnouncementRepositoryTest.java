package com.systa.rag.ingestion.db.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.List;

import com.systa.rag.testsupport.EmbeddedMongoTestSupport;
import com.systa.rag.ingestion.db.entity.Announcement;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.mongodb.test.autoconfigure.DataMongoTest;

@DataMongoTest
class AnnouncementRepositoryTest extends EmbeddedMongoTestSupport {

	@Autowired
	private AnnouncementRepository announcementRepository;

	@BeforeEach
	void clearCollection() {
		announcementRepository.deleteAll();
	}

	@Test
	void saveStoresAnnouncementWithOpenEndedValidity() {
		Announcement announcement = new Announcement(1, "Mandatory MFA Rollout",
				"MFA will be mandatory for all internal applications.", "IT",
				Instant.parse("2024-03-01T00:00:00Z"), null, "EMAIL");

		Announcement saved = announcementRepository.save(announcement);

		assertThat(saved).isEqualTo(announcement);
		assertThat(announcementRepository.count()).isEqualTo(1);
	}

	@Test
	void findByIdReturnsSavedAnnouncementWithNullEffectiveTo() {
		Announcement announcement = new Announcement(2, "Revised Work From Home Policy",
				"Employees may work remotely up to three days per week.", "HR",
				Instant.parse("2024-04-01T00:00:00Z"), null, "EMAIL");
		announcementRepository.save(announcement);

		Announcement found = announcementRepository.findById(2).orElseThrow();

		assertThat(found).isEqualTo(announcement);
		assertThat(found.effectiveTo()).isNull();
	}

	@Test
	void findByIdReturnsEmptyWhenAnnouncementDoesNotExist() {
		assertThat(announcementRepository.findById(999)).isEmpty();
	}

	@Test
	void findAllReturnsEverySavedAnnouncement() {
		Announcement first = new Announcement(1, "Subject 1", "Body 1", "HR",
				Instant.parse("2023-01-01T00:00:00Z"), Instant.parse("2024-03-31T00:00:00Z"), "EMAIL");
		Announcement second = new Announcement(2, "Subject 2", "Body 2", "Security",
				Instant.parse("2024-02-01T00:00:00Z"), null, "EMAIL");
		announcementRepository.saveAll(List.of(first, second));

		assertThat(announcementRepository.findAll()).containsExactlyInAnyOrder(first, second);
	}

	@Test
	void deleteByIdRemovesOnlyTheGivenAnnouncement() {
		Announcement keep = new Announcement(1, "Keep", "Keep body", "HR",
				Instant.parse("2024-01-01T00:00:00Z"), null, "EMAIL");
		Announcement remove = new Announcement(2, "Remove", "Remove body", "IT",
				Instant.parse("2024-01-01T00:00:00Z"), null, "EMAIL");
		announcementRepository.saveAll(List.of(keep, remove));

		announcementRepository.deleteById(2);

		assertThat(announcementRepository.existsById(2)).isFalse();
		assertThat(announcementRepository.findAll()).containsExactly(keep);
	}

}
