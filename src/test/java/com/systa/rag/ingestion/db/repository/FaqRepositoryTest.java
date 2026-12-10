package com.systa.rag.ingestion.db.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import com.systa.rag.testsupport.EmbeddedMongoTestSupport;
import com.systa.rag.ingestion.db.entity.Faq;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.mongodb.test.autoconfigure.DataMongoTest;

@DataMongoTest
class FaqRepositoryTest extends EmbeddedMongoTestSupport {

	@Autowired
	private FaqRepository faqRepository;

	@BeforeEach
	void clearCollection() {
		faqRepository.deleteAll();
	}

	@Test
	void saveStoresFaq() {
		Faq faq = new Faq(1, "How many paid leave days do employees get per year?",
				"Employees are entitled to 24 days of paid leave per calendar year.", "HR", "INTERNAL");

		Faq saved = faqRepository.save(faq);

		assertThat(saved).isEqualTo(faq);
		assertThat(faqRepository.count()).isEqualTo(1);
	}

	@Test
	void findByIdReturnsSavedFaq() {
		Faq faq = new Faq(2, "Is MFA required for internal applications?",
				"Yes, multi-factor authentication is mandatory.", "IT", "INTERNAL");
		faqRepository.save(faq);

		assertThat(faqRepository.findById(2)).contains(faq);
	}

	@Test
	void findByIdReturnsEmptyWhenFaqDoesNotExist() {
		assertThat(faqRepository.findById(999)).isEmpty();
	}

	@Test
	void findAllReturnsEverySavedFaq() {
		Faq first = new Faq(1, "Q1?", "A1.", "HR", "INTERNAL");
		Faq second = new Faq(2, "Q2?", "A2.", "IT", "RESTRICTED");
		faqRepository.saveAll(List.of(first, second));

		assertThat(faqRepository.findAll()).containsExactlyInAnyOrder(first, second);
	}

	@Test
	void deleteByIdRemovesOnlyTheGivenFaq() {
		Faq keep = new Faq(1, "Keep?", "Yes.", "HR", "INTERNAL");
		Faq remove = new Faq(2, "Remove?", "Gone.", "IT", "INTERNAL");
		faqRepository.saveAll(List.of(keep, remove));

		faqRepository.deleteById(2);

		assertThat(faqRepository.existsById(2)).isFalse();
		assertThat(faqRepository.findAll()).containsExactly(keep);
	}

}
