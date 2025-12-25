package com.devai.prompt;

import com.devai.context.model.ProjectContext;
import com.devai.llm.model.LlmRequest;

/**
 * Builds prompts for LLM requests.
 *
 * WHY: Different commands need different prompts:
 * - "explain" focuses on understanding
 * - "refactor" focuses on improvements
 * - "ask" is open-ended
 *
 * Each implementation knows how to structure its specific prompt.
 */
public interface PromptBuilder {

    /**
     * Build an LLM request from project context.
     *
     * @param context Collected code context
     * @return LLM request ready to send
     */
    LlmRequest buildRequest(ProjectContext context);
}
