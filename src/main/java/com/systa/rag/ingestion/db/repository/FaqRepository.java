package com.systa.rag.ingestion.db.repository;

import com.systa.rag.ingestion.db.entity.Faq;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface FaqRepository extends MongoRepository<Faq, Integer> {
}
