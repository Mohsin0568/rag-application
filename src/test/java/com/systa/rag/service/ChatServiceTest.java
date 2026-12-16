package com.systa.rag.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.systa.rag.dto.ChatRequest;
import com.systa.rag.dto.ChatResponse;
import com.systa.rag.prompt.PromptOrchestrator;
import com.systa.rag.prompt.model.ChatPrompt;
import com.systa.rag.prompt.model.PromptContext;
import com.systa.rag.prompt.model.SystemInstructions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ai.chat.client.ChatClient;

@ExtendWith(MockitoExtension.class)
class ChatServiceTest {

	@Mock
	private ChatClient chatClient;

	@Mock
	private ChatClient.ChatClientRequestSpec requestSpec;

	@Mock
	private ChatClient.CallResponseSpec callSpec;

	@Mock
	private PromptOrchestrator promptOrchestrator;

	private ChatService service() {
		return new ChatService(chatClient, promptOrchestrator);
	}

	private static ChatPrompt prompt(String groundingRule, String systemInstructions, String contextText) {
		return new ChatPrompt(groundingRule,
				new SystemInstructions(systemInstructions),
				new PromptContext(contextText));
	}

	private void stubModelChain(String system, String user, String answer) {
		when(chatClient.prompt()).thenReturn(requestSpec);
		when(requestSpec.system(system)).thenReturn(requestSpec);
		when(requestSpec.user(user)).thenReturn(requestSpec);
		when(requestSpec.call()).thenReturn(callSpec);
		when(callSpec.content()).thenReturn(answer);
	}

	@Test
	void returnsModelContentWrappedInResponse() {
		when(promptOrchestrator.build("What is RAG?"))
				.thenReturn(prompt("rules", "system", "context"));
		when(chatClient.prompt()).thenReturn(requestSpec);
		when(requestSpec.system("system")).thenReturn(requestSpec);
		when(requestSpec.user(org.mockito.ArgumentMatchers.anyString())).thenReturn(requestSpec);
		when(requestSpec.call()).thenReturn(callSpec);
		when(callSpec.content()).thenReturn("RAG combines retrieval with generation.");

		ChatResponse response = service().chat(new ChatRequest("What is RAG?"));

		assertThat(response).isEqualTo(new ChatResponse("RAG combines retrieval with generation."));
	}

	@Test
	void buildsPromptFromTheUserMessage() {
		when(promptOrchestrator.build("leave policy"))
				.thenReturn(prompt("rules", "system", "context"));
		stubModelChain("system", "rules\n\ncontextUser Question: leave policy", "ok");

		service().chat(new ChatRequest("leave policy"));

		verify(promptOrchestrator).build("leave policy");
	}

	@Test
	void sendsSystemInstructionsAsTheSystemMessage() {
		when(promptOrchestrator.build("policy"))
				.thenReturn(prompt("rules", "You are an assistant.", "context"));
		stubModelChain("You are an assistant.", "rules\n\ncontextUser Question: policy", "answer");

		ChatResponse response = service().chat(new ChatRequest("policy"));

		assertThat(response).isEqualTo(new ChatResponse("answer"));
		verify(requestSpec).system("You are an assistant.");
	}

	@Test
	void userMessageCombinesGroundingRuleContextAndQuestionInOrder() {
		when(promptOrchestrator.build("policy"))
				.thenReturn(prompt("Use ONLY the context.", "system",
						"Context: 0\n[PDF: HR.pdf]\nLeave needs approval.\n\n"));
		stubModelChain("system",
				"Use ONLY the context.\n\n"
						+ "Context: 0\n[PDF: HR.pdf]\nLeave needs approval.\n\n"
						+ "User Question: policy",
				"answer");

		service().chat(new ChatRequest("policy"));

		verify(requestSpec).user("Use ONLY the context.\n\n"
				+ "Context: 0\n[PDF: HR.pdf]\nLeave needs approval.\n\n"
				+ "User Question: policy");
	}

	@Test
	void emptyContextStillSendsGroundingRuleAndQuestion() {
		when(promptOrchestrator.build("unknown topic"))
				.thenReturn(prompt("Say you do not know.", "system", ""));
		stubModelChain("system", "Say you do not know.\n\nUser Question: unknown topic", "I don't know.");

		ChatResponse response = service().chat(new ChatRequest("unknown topic"));

		assertThat(response).isEqualTo(new ChatResponse("I don't know."));
		verify(requestSpec).user("Say you do not know.\n\nUser Question: unknown topic");
	}

	@Test
	void orchestratorFailureIsPropagatedWithoutCallingTheModel() {
		when(promptOrchestrator.build("boom"))
				.thenThrow(new IllegalStateException("vector store down"));

		assertThatThrownBy(() -> service().chat(new ChatRequest("boom")))
				.isInstanceOf(IllegalStateException.class)
				.hasMessage("vector store down");
		verifyNoInteractions(chatClient);
	}

	@Test
	void propagatesModelFailure() {
		when(promptOrchestrator.build("boom"))
				.thenReturn(prompt("rules", "system", "context"));
		when(chatClient.prompt()).thenReturn(requestSpec);
		when(requestSpec.system("system")).thenReturn(requestSpec);
		when(requestSpec.user(org.mockito.ArgumentMatchers.anyString())).thenReturn(requestSpec);
		when(requestSpec.call()).thenThrow(new IllegalStateException("model unavailable"));

		assertThatThrownBy(() -> service().chat(new ChatRequest("boom")))
				.isInstanceOf(IllegalStateException.class)
				.hasMessage("model unavailable");
	}
}
