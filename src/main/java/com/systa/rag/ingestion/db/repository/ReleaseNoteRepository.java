package com.systa.rag.ingestion.db.repository;

import com.systa.rag.ingestion.db.entity.ReleaseNote;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface ReleaseNoteRepository extends MongoRepository<ReleaseNote, Integer> {
}
