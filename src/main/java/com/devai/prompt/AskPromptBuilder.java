package com.devai.prompt;

import com.devai.context.model.FileContext;
import com.devai.context.model.ProjectContext;
import com.devai.llm.model.LlmRequest;

/**
 * Builds prompts for "ask" command.
 *
 * DIFFERENT FROM EXPLAIN/REFACTOR:
 * - User provides a question
 * - May or may not have specific files
 * - More conversational
 */
public class AskPromptBuilder implements PromptBuilder {

    @Override
    public LlmRequest buildRequest(ProjectContext context) {
        String systemPrompt = SystemPrompts.ASK;
        String userPrompt = buildUserPrompt(context);

        return new LlmRequest.Builder()
            .systemPrompt(systemPrompt)
            .userPrompt(userPrompt)
            .maxTokens(4096)
            .temperature(0.5)  // Higher temperature for conversational responses
            .stream(true)
            .build();
    }

    private String buildUserPrompt(ProjectContext context) {
        StringBuilder prompt = new StringBuilder();

        // Add any files that were loaded (optional for "ask")
        for (FileContext file : context.getAllFiles()) {
            prompt.append("File: ")
                  .append(file.getRelativePath(context.getProjectRoot()))
                  .append("\n---\n")
                  .append(file.getContent())
                  .append("\n---\n\n");
        }

        // Add user question
        prompt.append("Question: ")
              .append(context.getUserQuery());

        return prompt.toString();
    }
}
