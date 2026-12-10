package com.systa.rag.ingestion.db.entity;

import java.time.Instant;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

@Document(collection = "release_notes")
public record ReleaseNote(
		@Id Integer id,
		String version,
		String summary,
		String details,
		@Field("release_date") Instant releaseDate) {
}
