package com.systa.rag.prompt;

import static org.assertj.core.api.Assertions.assertThat;

import com.systa.rag.prompt.model.PromptContext;
import org.junit.jupiter.api.Test;

class GroundingPolicyTest {

	private static final String NO_CONTEXT_RULES = """
			You do not have sufficient information to answer the question.
			Respond clearly that you do not know.
			Do not guess or infer.
			""";

	private static final String GROUNDED_RULES = """
			Answer the user's question using ONLY the provided context.
			If the answer is not present in the context, say that you do not know.
			Do not use prior knowledge.
			""";

	private final GroundingPolicy policy = new GroundingPolicy();

	@Test
	void nullContextReturnsNoContextRules() {
		assertThat(policy.groundingRules(null)).isEqualTo(NO_CONTEXT_RULES);
	}

	@Test
	void nullContextTextReturnsNoContextRules() {
		assertThat(policy.groundingRules(new PromptContext(null))).isEqualTo(NO_CONTEXT_RULES);
	}

	@Test
	void emptyContextTextReturnsNoContextRules() {
		assertThat(policy.groundingRules(new PromptContext(""))).isEqualTo(NO_CONTEXT_RULES);
	}

	@Test
	void whitespaceOnlyContextTextReturnsNoContextRules() {
		assertThat(policy.groundingRules(new PromptContext(" \n\t  "))).isEqualTo(NO_CONTEXT_RULES);
	}

	@Test
	void nonBlankContextReturnsGroundedRules() {
		PromptContext context = new PromptContext("Context: 0\nPasswords reset from the admin console.\n\n");

		assertThat(policy.groundingRules(context)).isEqualTo(GROUNDED_RULES);
	}
}
