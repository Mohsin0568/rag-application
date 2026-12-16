package com.systa.rag.prompt;

import com.systa.rag.prompt.model.ChatPrompt;
import com.systa.rag.prompt.model.PromptContext;
import com.systa.rag.prompt.model.SystemInstructions;
import com.systa.rag.retrieval.RetrievalService;
import com.systa.rag.retrieval.model.RetrievalResult;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@AllArgsConstructor
public class PromptOrchestrator {

    private final RetrievalService retrievalService;

    public ChatPrompt build(final String userQuery){
        final RetrievalResult retrievalResult = retrievalService.retrieve(userQuery);

        final PromptContext promptContext = new ContextBuilder().buildContext(retrievalResult);
        final String groundingRules = new GroundingPolicy().groundingRules(promptContext);
        final SystemInstructions systemInstructions = new SystemPromptLoader().load();

        return new ChatPrompt(groundingRules, systemInstructions, promptContext);
    }
}
