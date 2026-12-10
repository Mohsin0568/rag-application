package com.systa.rag.ingestion.db.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.List;

import com.systa.rag.testsupport.EmbeddedMongoTestSupport;
import com.systa.rag.ingestion.db.entity.ReleaseNote;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.mongodb.test.autoconfigure.DataMongoTest;

@DataMongoTest
class ReleaseNoteRepositoryTest extends EmbeddedMongoTestSupport {

	@Autowired
	private ReleaseNoteRepository releaseNoteRepository;

	@BeforeEach
	void clearCollection() {
		releaseNoteRepository.deleteAll();
	}

	@Test
	void saveStoresReleaseNote() {
		ReleaseNote note = new ReleaseNote(1, "v2.1", "Improved authentication performance",
				"Optimized token validation.", Instant.parse("2024-01-15T00:00:00Z"));

		ReleaseNote saved = releaseNoteRepository.save(note);

		assertThat(saved).isEqualTo(note);
		assertThat(releaseNoteRepository.count()).isEqualTo(1);
	}

	@Test
	void findByIdReturnsSavedReleaseNoteWithDate() {
		ReleaseNote note = new ReleaseNote(2, "v2.2", "Enhanced role-based access control",
				"Finer-grained permissions.", Instant.parse("2024-02-10T00:00:00Z"));
		releaseNoteRepository.save(note);

		ReleaseNote found = releaseNoteRepository.findById(2).orElseThrow();

		assertThat(found).isEqualTo(note);
		assertThat(found.releaseDate()).isEqualTo(Instant.parse("2024-02-10T00:00:00Z"));
	}

	@Test
	void findByIdReturnsEmptyWhenReleaseNoteDoesNotExist() {
		assertThat(releaseNoteRepository.findById(999)).isEmpty();
	}

	@Test
	void findAllReturnsEverySavedReleaseNote() {
		ReleaseNote first = new ReleaseNote(1, "v2.1", "Summary 1", "Details 1", Instant.parse("2024-01-15T00:00:00Z"));
		ReleaseNote second = new ReleaseNote(2, "v2.2", "Summary 2", "Details 2", Instant.parse("2024-02-10T00:00:00Z"));
		releaseNoteRepository.saveAll(List.of(first, second));

		assertThat(releaseNoteRepository.findAll()).containsExactlyInAnyOrder(first, second);
	}

	@Test
	void deleteByIdRemovesOnlyTheGivenReleaseNote() {
		ReleaseNote keep = new ReleaseNote(1, "v2.1", "Keep", "Keep details", Instant.parse("2024-01-15T00:00:00Z"));
		ReleaseNote remove = new ReleaseNote(2, "v2.2", "Remove", "Remove details", Instant.parse("2024-02-10T00:00:00Z"));
		releaseNoteRepository.saveAll(List.of(keep, remove));

		releaseNoteRepository.deleteById(2);

		assertThat(releaseNoteRepository.existsById(2)).isFalse();
		assertThat(releaseNoteRepository.findAll()).containsExactly(keep);
	}

}
