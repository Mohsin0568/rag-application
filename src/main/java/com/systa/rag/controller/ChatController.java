package com.systa.rag.controller;

import com.systa.rag.dto.ChatRequest;
import com.systa.rag.dto.ChatResponse;
import com.systa.rag.service.ChatService;
import lombok.AllArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/chat")
@AllArgsConstructor
public class ChatController {

    private final ChatService chatService;

    @PostMapping
    public ChatResponse chat(@RequestBody final ChatRequest chatRequest){
        return chatService.chat(chatRequest);
    }
}
