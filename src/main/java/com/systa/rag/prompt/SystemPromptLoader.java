package com.systa.rag.prompt;

import com.systa.rag.prompt.model.SystemInstructions;
import org.springframework.core.io.ClassPathResource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

public class SystemPromptLoader {

    private static final String DEFAULT_SYSTEM_PROMPT_PATH = "prompts/system-prompt.st";

    private final String systemPromptPath;

    public SystemPromptLoader() {
        this(DEFAULT_SYSTEM_PROMPT_PATH);
    }

    SystemPromptLoader(String systemPromptPath) {
        this.systemPromptPath = systemPromptPath;
    }

    public SystemInstructions load() {
        try {
            ClassPathResource resource = new ClassPathResource(systemPromptPath);

            String prompt = new String(
                    resource.getInputStream().readAllBytes(),
                    StandardCharsets.UTF_8
            );
            return new SystemInstructions(prompt);
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to load system prompt from " + systemPromptPath, ex);
        }
    }
}
