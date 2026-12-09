package com.systa.rag.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Full-context test of POST /api/chat. Only the ChatModel is mocked, so the real
 * ChatClient bean, ChatService and controller run end to end without calling OpenAI.
 * The API key is overridden with a dummy value so the test never uses OPEN_API_KEY
 * from the environment, even if another OpenAI-backed bean is added later.
 */
@SpringBootTest(properties = "spring.ai.openai.api-key=test-dummy-key")
@AutoConfigureMockMvc
class ChatControllerIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private ChatModel chatModel;

	@BeforeEach
	void setUp() {
		// ChatClient reads the model's options when building a request; a bare mock returns null.
		when(chatModel.getOptions()).thenReturn(ChatOptions.builder().build());
	}

	@Test
	void chatEndpointReturnsModelAnswer() throws Exception {
		when(chatModel.call(any(Prompt.class)))
				.thenReturn(new org.springframework.ai.chat.model.ChatResponse(
						List.of(new Generation(new AssistantMessage("Hello from the model")))));

		mockMvc.perform(post("/api/chat")
						.contentType("application/json")
						.content("{\"userMessage\":\"Hi\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.queryResponse").value("Hello from the model"));
	}

	@Test
	void userMessageReachesTheModel() throws Exception {
		when(chatModel.call(any(Prompt.class)))
				.thenReturn(new org.springframework.ai.chat.model.ChatResponse(
						List.of(new Generation(new AssistantMessage("ok")))));

		mockMvc.perform(post("/api/chat")
						.contentType("application/json")
						.content("{\"userMessage\":\"Explain retrieval\"}"))
				.andExpect(status().isOk());

		ArgumentCaptor<Prompt> captor = ArgumentCaptor.forClass(Prompt.class);
		verify(chatModel).call(captor.capture());
		assertThat(captor.getValue().getUserMessage().getText()).isEqualTo("Explain retrieval");
	}

}
