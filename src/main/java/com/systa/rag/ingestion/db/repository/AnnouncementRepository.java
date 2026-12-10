package com.systa.rag.ingestion.db.repository;

import com.systa.rag.ingestion.db.entity.Announcement;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface AnnouncementRepository extends MongoRepository<Announcement, Integer> {
}
