package com.systa.rag.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.systa.rag.dto.ChatRequest;
import com.systa.rag.dto.ChatResponse;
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

	@Test
	void returnsModelContentWrappedInResponse() {
		when(chatClient.prompt()).thenReturn(requestSpec);
		when(requestSpec.user("What is RAG?")).thenReturn(requestSpec);
		when(requestSpec.call()).thenReturn(callSpec);
		when(callSpec.content()).thenReturn("RAG combines retrieval with generation.");

		ChatService service = new ChatService(chatClient);

		ChatResponse response = service.chat(new ChatRequest("What is RAG?"));

		assertThat(response).isEqualTo(new ChatResponse("RAG combines retrieval with generation."));
	}

	@Test
	void sendsUserMessageToModelUnchanged() {
		when(chatClient.prompt()).thenReturn(requestSpec);
		when(requestSpec.user("hello")).thenReturn(requestSpec);
		when(requestSpec.call()).thenReturn(callSpec);
		when(callSpec.content()).thenReturn("hi");

		new ChatService(chatClient).chat(new ChatRequest("hello"));

		verify(requestSpec).user("hello");
	}

	@Test
	void propagatesModelFailure() {
		when(chatClient.prompt()).thenReturn(requestSpec);
		when(requestSpec.user("boom")).thenReturn(requestSpec);
		when(requestSpec.call()).thenThrow(new IllegalStateException("model unavailable"));

		ChatService service = new ChatService(chatClient);

		assertThatThrownBy(() -> service.chat(new ChatRequest("boom")))
				.isInstanceOf(IllegalStateException.class)
				.hasMessage("model unavailable");
	}

}
