package com.systa.rag.service;

import com.systa.rag.chunking.model.Chunk;
import com.systa.rag.dto.ChatRequest;
import com.systa.rag.dto.ChatResponse;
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
    private final RetrievalService retrievalService;

    public ChatResponse chat(final ChatRequest userRequest){

        final RetrievalResult retrievalResult = retrievalService.retrieve(userRequest.userMessage());
        final String context = buildContext(retrievalResult);

        final String chatResponse = chatClient.prompt()
                .system(context)
                .user(userRequest.userMessage())
                .call().content();

        return new ChatResponse(chatResponse);
    }

    private String buildContext(final RetrievalResult retrievalResult){
        final List<Chunk> chunkList = retrievalResult.chunks();
        final StringBuilder contextString = new StringBuilder();
        for (Chunk chunk: chunkList){
            contextString.append(chunk.content()).append("\n\n");
        }
        return contextString.toString();
    }

}
