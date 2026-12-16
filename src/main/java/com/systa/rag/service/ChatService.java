package com.systa.rag.service;

import com.systa.rag.chunking.model.Chunk;
import com.systa.rag.dto.ChatRequest;
import com.systa.rag.dto.ChatResponse;
import com.systa.rag.prompt.PromptOrchestrator;
import com.systa.rag.prompt.model.ChatPrompt;
import com.systa.rag.retrieval.RetrievalService;
import com.systa.rag.retrieval.model.RetrievalResult;
import lombok.AllArgsConstructor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@AllArgsConstructor
public class ChatService {

    private final ChatClient chatClient;
    private final PromptOrchestrator promptOrchestrator;

    public ChatResponse chat(final ChatRequest userRequest){

        final ChatPrompt chatPrompt = promptOrchestrator.build(userRequest.userMessage());

        final String llmInput = chatPrompt.groundingRule() +
                "\n\n" +
                chatPrompt.promptContext().contextText() +
                "User Question: " +
                userRequest.userMessage();

        final String chatResponse = chatClient.prompt()
                .system(chatPrompt.systemInstructions().instructions())
                .user(llmInput)
                .call().content();

        return new ChatResponse(chatResponse);
    }

}
