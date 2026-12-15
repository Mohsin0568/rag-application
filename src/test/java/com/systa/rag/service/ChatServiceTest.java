package com.systa.rag.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;

import com.systa.rag.chunking.model.Chunk;
import com.systa.rag.dto.ChatRequest;
import com.systa.rag.dto.ChatResponse;
import com.systa.rag.retrieval.RetrievalService;
import com.systa.rag.retrieval.model.RetrievalResult;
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
	private RetrievalService retrievalService;

	private ChatService service() {
		return new ChatService(chatClient, retrievalService);
	}

	private static Chunk chunk(String content) {
		return new Chunk("WIKI", content, Map.of("source", "WIKI"), 0);
	}

	@Test
	void returnsModelContentWrappedInResponse() {
		when(retrievalService.retrieve("What is RAG?")).thenReturn(new RetrievalResult(List.of()));
		when(chatClient.prompt()).thenReturn(requestSpec);
		when(requestSpec.system(anyString())).thenReturn(requestSpec);
		when(requestSpec.user("What is RAG?")).thenReturn(requestSpec);
		when(requestSpec.call()).thenReturn(callSpec);
		when(callSpec.content()).thenReturn("RAG combines retrieval with generation.");

		ChatResponse response = service().chat(new ChatRequest("What is RAG?"));

		assertThat(response).isEqualTo(new ChatResponse("RAG combines retrieval with generation."));
	}

	@Test
	void retrievedChunksAreSentAsSystemContextInOrder() {
		when(retrievalService.retrieve("policy")).thenReturn(
				new RetrievalResult(List.of(chunk("first chunk"), chunk("second chunk"))));
		when(chatClient.prompt()).thenReturn(requestSpec);
		when(requestSpec.system("first chunk\n\nsecond chunk\n\n")).thenReturn(requestSpec);
		when(requestSpec.user("policy")).thenReturn(requestSpec);
		when(requestSpec.call()).thenReturn(callSpec);
		when(callSpec.content()).thenReturn("answer");

		ChatResponse response = service().chat(new ChatRequest("policy"));

		assertThat(response).isEqualTo(new ChatResponse("answer"));
		verify(requestSpec).system("first chunk\n\nsecond chunk\n\n");
	}

	@Test
	void emptyRetrievalSendsEmptySystemContext() {
		when(retrievalService.retrieve("unknown topic")).thenReturn(new RetrievalResult(List.of()));
		when(chatClient.prompt()).thenReturn(requestSpec);
		when(requestSpec.system("")).thenReturn(requestSpec);
		when(requestSpec.user("unknown topic")).thenReturn(requestSpec);
		when(requestSpec.call()).thenReturn(callSpec);
		when(callSpec.content()).thenReturn("I don't know.");

		ChatResponse response = service().chat(new ChatRequest("unknown topic"));

		assertThat(response).isEqualTo(new ChatResponse("I don't know."));
		verify(requestSpec).system("");
	}

	@Test
	void sendsUserMessageToModelUnchanged() {
		when(retrievalService.retrieve("hello")).thenReturn(new RetrievalResult(List.of()));
		when(chatClient.prompt()).thenReturn(requestSpec);
		when(requestSpec.system(anyString())).thenReturn(requestSpec);
		when(requestSpec.user("hello")).thenReturn(requestSpec);
		when(requestSpec.call()).thenReturn(callSpec);
		when(callSpec.content()).thenReturn("hi");

		service().chat(new ChatRequest("hello"));

		verify(requestSpec).user("hello");
	}

	@Test
	void retrievesUsingTheUserMessage() {
		when(retrievalService.retrieve("leave policy")).thenReturn(new RetrievalResult(List.of()));
		when(chatClient.prompt()).thenReturn(requestSpec);
		when(requestSpec.system(anyString())).thenReturn(requestSpec);
		when(requestSpec.user("leave policy")).thenReturn(requestSpec);
		when(requestSpec.call()).thenReturn(callSpec);
		when(callSpec.content()).thenReturn("ok");

		service().chat(new ChatRequest("leave policy"));

		verify(retrievalService).retrieve("leave policy");
	}

	@Test
	void retrievalFailureIsPropagatedWithoutCallingTheModel() {
		when(retrievalService.retrieve("boom")).thenThrow(new IllegalStateException("vector store down"));

		assertThatThrownBy(() -> service().chat(new ChatRequest("boom")))
				.isInstanceOf(IllegalStateException.class)
				.hasMessage("vector store down");
		verifyNoInteractions(chatClient);
	}

	@Test
	void propagatesModelFailure() {
		when(retrievalService.retrieve("boom")).thenReturn(new RetrievalResult(List.of()));
		when(chatClient.prompt()).thenReturn(requestSpec);
		when(requestSpec.system(anyString())).thenReturn(requestSpec);
		when(requestSpec.user("boom")).thenReturn(requestSpec);
		when(requestSpec.call()).thenThrow(new IllegalStateException("model unavailable"));

		assertThatThrownBy(() -> service().chat(new ChatRequest("boom")))
				.isInstanceOf(IllegalStateException.class)
				.hasMessage("model unavailable");
	}

}
