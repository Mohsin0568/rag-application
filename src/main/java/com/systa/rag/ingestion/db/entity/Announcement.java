package com.systa.rag.ingestion.db.entity;

import java.time.Instant;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

@Document(collection = "announcements")
public record Announcement(
		@Id Integer id,
		String subject,
		String body,
		String category,
		@Field("effective_from") Instant effectiveFrom,
		@Field("effective_to") Instant effectiveTo,
		@Field("source_type") String sourceType) {
}
