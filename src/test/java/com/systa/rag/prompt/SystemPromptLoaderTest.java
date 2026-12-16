package com.systa.rag.prompt;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;

import com.systa.rag.prompt.model.SystemInstructions;
import org.junit.jupiter.api.Test;

class SystemPromptLoaderTest {

	private static final String TEST_PROMPT_PATH = "prompt/system-prompt.st";

	@Test
	void loadsPromptTextFromTestResourceFile() {
		SystemPromptLoader loader = new SystemPromptLoader(TEST_PROMPT_PATH);

		SystemInstructions instructions = loader.load();

		assertThat(instructions.instructions()).isEqualTo("""
				You are a test assistant.

				Answer only from the provided context.
				If the context does not contain the answer, say so.
				""");
	}

	@Test
	void throwsIllegalStateExceptionWhenPromptFileIsMissing() {
		SystemPromptLoader loader = new SystemPromptLoader("prompt/does-not-exist.st");

		assertThatThrownBy(loader::load)
				.isInstanceOf(IllegalStateException.class)
				.hasMessage("Failed to load system prompt from prompt/does-not-exist.st")
				.hasCauseInstanceOf(IOException.class);
	}

	@Test
	void defaultLoaderReadsMainSystemPrompt() {
		SystemInstructions instructions = new SystemPromptLoader().load();

		assertThat(instructions.instructions())
				.startsWith("You are an internal knowledge assistant for NexaCorp.")
				.contains("Do not make up information.");
	}
}
