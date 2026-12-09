package com.systa.rag.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.systa.rag.dto.ChatRequest;
import com.systa.rag.dto.ChatResponse;
import com.systa.rag.service.ChatService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(ChatController.class)
class ChatControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private ChatService chatService;

	@Test
	void postReturnsModelResponseAsJson() throws Exception {
		when(chatService.chat(any(ChatRequest.class))).thenReturn(new ChatResponse("Hello there"));

		mockMvc.perform(post("/api/chat")
						.contentType("application/json")
						.content("{\"userMessage\":\"Hi\"}"))
				.andExpect(status().isOk())
				.andExpect(content().contentTypeCompatibleWith("application/json"))
				.andExpect(jsonPath("$.queryResponse").value("Hello there"));
	}

	@Test
	void postPassesUserMessageToService() throws Exception {
		when(chatService.chat(any(ChatRequest.class))).thenReturn(new ChatResponse("ok"));

		mockMvc.perform(post("/api/chat")
						.contentType("application/json")
						.content("{\"userMessage\":\"What is RAG?\"}"))
				.andExpect(status().isOk());

		verify(chatService).chat(new ChatRequest("What is RAG?"));
	}

	@Test
	void malformedJsonReturnsBadRequest() throws Exception {
		mockMvc.perform(post("/api/chat")
						.contentType("application/json")
						.content("{not valid json"))
				.andExpect(status().isBadRequest());
	}

}
