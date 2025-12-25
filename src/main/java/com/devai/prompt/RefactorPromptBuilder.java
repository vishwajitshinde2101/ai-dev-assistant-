package com.devai.prompt;

import com.devai.context.model.FileContext;
import com.devai.context.model.ProjectContext;
import com.devai.llm.model.LlmRequest;

/**
 * Builds prompts for "refactor" command.
 *
 * Similar to ExplainPromptBuilder but with different instructions
 * and higher temperature for creative suggestions.
 */
public class RefactorPromptBuilder implements PromptBuilder {

    private final String focus;  // Optional focus area (e.g., "security", "performance")

    public RefactorPromptBuilder() {
        this.focus = null;
    }

    public RefactorPromptBuilder(String focus) {
        this.focus = focus;
    }

    @Override
    public LlmRequest buildRequest(ProjectContext context) {
        String systemPrompt = SystemPrompts.REFACTOR;
        String userPrompt = buildUserPrompt(context);

        return new LlmRequest.Builder()
            .systemPrompt(systemPrompt)
            .userPrompt(userPrompt)
            .maxTokens(4096)
            .temperature(0.4)  // Slightly higher for creative suggestions
            .stream(true)
            .build();
    }

    private String buildUserPrompt(ProjectContext context) {
        StringBuilder prompt = new StringBuilder();

        // Add target file
        FileContext target = context.getTargetFile();
        if (target != null) {
            prompt.append("File: ")
                  .append(target.getRelativePath(context.getProjectRoot()))
                  .append("\n---\n")
                  .append(target.getContent())
                  .append("\n---\n\n");
        }

        // Add related files
        if (!context.getRelatedFiles().isEmpty()) {
            prompt.append("Related Files:\n\n");
            for (FileContext related : context.getRelatedFiles()) {
                prompt.append("File: ")
                      .append(related.getRelativePath(context.getProjectRoot()))
                      .append("\n---\n")
                      .append(related.getContent())
                      .append("\n---\n\n");
            }
        }

        // Add instruction with optional focus
        if (focus != null && !focus.isEmpty()) {
            prompt.append("Please suggest refactoring improvements, focusing on: ")
                  .append(focus);
        } else {
            prompt.append("Please suggest refactoring improvements.");
        }

        return prompt.toString();
    }
}
