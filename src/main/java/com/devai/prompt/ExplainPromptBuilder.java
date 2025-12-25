package com.devai.prompt;

import com.devai.context.model.FileContext;
import com.devai.context.model.ProjectContext;
import com.devai.llm.model.LlmRequest;

/**
 * Builds prompts for "explain" command.
 *
 * PROMPT STRUCTURE:
 * 1. System: Define AI role as code explainer
 * 2. User: Provide target file + dependencies + instructions
 *
 * EXAMPLE OUTPUT:
 * ```
 * File: src/main/java/com/example/UserService.java
 * ---
 * [file contents]
 * ---
 *
 * Related Files:
 * File: src/main/java/com/example/User.java
 * ---
 * [file contents]
 * ---
 *
 * Please explain this code.
 * ```
 */
public class ExplainPromptBuilder implements PromptBuilder {

    @Override
    public LlmRequest buildRequest(ProjectContext context) {
        String systemPrompt = SystemPrompts.EXPLAIN;
        String userPrompt = buildUserPrompt(context);

        return new LlmRequest.Builder()
            .systemPrompt(systemPrompt)
            .userPrompt(userPrompt)
            .maxTokens(4096)
            .temperature(0.3)  // Lower temperature for focused analysis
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

        // Add instruction
        prompt.append("Please explain this code.");

        return prompt.toString();
    }
}
