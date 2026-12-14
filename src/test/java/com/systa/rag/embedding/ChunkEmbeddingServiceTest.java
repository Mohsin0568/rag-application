package com.systa.rag.embedding;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Map;

import com.systa.rag.chunking.model.Chunk;
import com.systa.rag.embedding.model.EmbeddedChunk;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ai.embedding.EmbeddingModel;

@ExtendWith(MockitoExtension.class)
class ChunkEmbeddingServiceTest {

	@Mock
	private EmbeddingModel embeddingModel;

	private ChunkEmbeddingService service() {
		return new ChunkEmbeddingService(embeddingModel);
	}

	private static Chunk chunk(String content) {
		return new Chunk("WIKI", content, Map.of("fileName", "api-guidelines.md", "index", 0), 0);
	}

	@Test
	void embedReturnsTheSameChunkWithTheModelVector() {
		Chunk chunk = chunk("Use clear and consistent naming conventions");
		when(embeddingModel.embed(chunk.content())).thenReturn(new float[] {0.1f, 0.2f, 0.3f});

		EmbeddedChunk result = service().embed(chunk);

		assertThat(result.chunk()).isEqualTo(new Chunk(
				"WIKI",
				"Use clear and consistent naming conventions",
				Map.of("fileName", "api-guidelines.md", "index", 0),
				0));
		assertThat(result.vector()).containsExactly(0.1f, 0.2f, 0.3f);
	}

	@Test
	void embedSendsOnlyTheChunkContentToTheModel() {
		Chunk chunk = chunk("Refresh tokens are securely stored");
		when(embeddingModel.embed(chunk.content())).thenReturn(new float[] {1.0f});

		service().embed(chunk);

		verify(embeddingModel).embed("Refresh tokens are securely stored");
	}

	@Test
	void embedPassesThroughAnEmptyVectorFromTheModel() {
		Chunk chunk = chunk("");
		when(embeddingModel.embed("")).thenReturn(new float[0]);

		EmbeddedChunk result = service().embed(chunk);

		assertThat(result.chunk()).isSameAs(chunk);
		assertThat(result.vector()).isEmpty();
	}

	@Test
	void embedPropagatesModelFailures() {
		Chunk chunk = chunk("Some content");
		when(embeddingModel.embed(chunk.content())).thenThrow(new IllegalStateException("model unavailable"));

		assertThatThrownBy(() -> service().embed(chunk))
				.isInstanceOf(IllegalStateException.class)
				.hasMessage("model unavailable");
	}
}
