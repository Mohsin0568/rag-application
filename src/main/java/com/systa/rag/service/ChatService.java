package com.systa.rag.service;

import com.systa.rag.dto.ChatRequest;
import com.systa.rag.dto.ChatResponse;
import lombok.AllArgsConstructor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

@Service
@AllArgsConstructor
public class ChatService {

    private final ChatClient chatClient;

    public ChatResponse chat(final ChatRequest userRequest){
        final String chatResponse = chatClient.prompt()
                .user(userRequest.userMessage())
                .call().content();

        return new ChatResponse(chatResponse);
    }

}
