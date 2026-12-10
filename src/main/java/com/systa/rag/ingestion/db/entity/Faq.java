package com.systa.rag.ingestion.db.entity;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "faqs")
public record Faq(
		@Id Integer id,
		String question,
		String answer,
		String department,
		String visibility) {
}
