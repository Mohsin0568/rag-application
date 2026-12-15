package com.systa.rag.retrieval.model;

import com.systa.rag.chunking.model.Chunk;

import java.util.List;

public record RetrievalResult (List<Chunk> chunks){
}
