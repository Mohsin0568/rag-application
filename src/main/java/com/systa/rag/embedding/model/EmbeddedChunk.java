package com.systa.rag.embedding.model;

import com.systa.rag.chunking.model.Chunk;

public record EmbeddedChunk (Chunk chunk, float[] vector) {
}
