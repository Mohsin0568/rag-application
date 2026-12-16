package com.systa.rag.prompt.model;

public record ChatPrompt (String groundingRule,
                          SystemInstructions systemInstructions,
                          PromptContext promptContext) {
}
