package com.systa.rag.prompt;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;

import com.systa.rag.chunking.model.Chunk;
import com.systa.rag.prompt.model.ChatPrompt;
import com.systa.rag.retrieval.RetrievalService;
import com.systa.rag.retrieval.model.RetrievalResult;
import org.junit.jupiter.api.Test;

class PromptOrchestratorTest {

	private static final String NO_CONTEXT_RULES = """
			You do not have sufficient information to answer the question.
			Respond clearly that you do not know.
			Do not guess or infer.
			""";

	private static final String GROUNDED_RULES = """
			Answer the user's question using ONLY the provided context.
			If the answer is not present in the context, say that you do not know.
			Do not use prior knowledge.
			""";

	private final RetrievalService retrievalService = mock(RetrievalService.class);
	private final PromptOrchestrator orchestrator = new PromptOrchestrator(retrievalService);

	@Test
	void retrievesChunksForTheUserQuery() {
		when(retrievalService.retrieve(anyString())).thenReturn(new RetrievalResult(List.of()));

		orchestrator.build("How do I reset my password?");

		verify(retrievalService).retrieve("How do I reset my password?");
	}

	@Test
	void buildsContextAndGroundedRulesWhenChunksAreRetrieved() {
		Chunk chunk = new Chunk("WIKI", "Reset passwords from the admin console.",
				Map.of("source", "WIKI", "fileName", "api-guidelines.md"), 0);
		when(retrievalService.retrieve(anyString())).thenReturn(new RetrievalResult(List.of(chunk)));

		ChatPrompt prompt = orchestrator.build("How do I reset my password?");

		assertThat(prompt.promptContext().contextText())
				.isEqualTo("Context: 0\n[WIKI: api-guidelines.md]\nReset passwords from the admin console.\n\n");
		assertThat(prompt.groundingRule()).isEqualTo(GROUNDED_RULES);
	}

	@Test
	void usesNoContextRulesWhenNothingIsRetrieved() {
		when(retrievalService.retrieve(anyString())).thenReturn(new RetrievalResult(List.of()));

		ChatPrompt prompt = orchestrator.build("Unknown question");

		assertThat(prompt.promptContext().contextText()).isEmpty();
		assertThat(prompt.groundingRule()).isEqualTo(NO_CONTEXT_RULES);
	}

	@Test
	void loadsSystemInstructionsFromTheMainPromptFile() {
		when(retrievalService.retrieve(anyString())).thenReturn(new RetrievalResult(List.of()));

		ChatPrompt prompt = orchestrator.build("Any question");

		assertThat(prompt.systemInstructions().instructions())
				.startsWith("You are an internal knowledge assistant for NexaCorp.")
				.contains("Do not make up information.");
	}
}
