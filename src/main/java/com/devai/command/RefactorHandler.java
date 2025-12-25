package com.devai.command;

import com.devai.context.ContextCollector;
import com.devai.context.model.ProjectContext;
import com.devai.llm.LlmClient;
import com.devai.llm.model.LlmRequest;
import com.devai.llm.model.LlmResponse;
import com.devai.prompt.PromptBuilder;
import com.devai.prompt.RefactorPromptBuilder;

import java.io.IOException;

/**
 * Handler for "refactor" command.
 *
 * Similar to ExplainHandler but with refactoring focus.
 * Supports optional --focus parameter for targeted improvements.
 */
public class RefactorHandler implements CommandHandler {

    private final String filePath;
    private final String focus;  // Optional focus area
    private final ContextCollector contextCollector;
    private final LlmClient llmClient;
    private final PromptBuilder promptBuilder;

    public RefactorHandler(String filePath, String focus, ContextCollector contextCollector, LlmClient llmClient) {
        this.filePath = filePath;
        this.focus = focus;
        this.contextCollector = contextCollector;
        this.llmClient = llmClient;
        this.promptBuilder = new RefactorPromptBuilder(focus);
    }

    @Override
    public void execute() throws IOException {
        // Step 1: Collect context
        System.out.println("📁 Loading " + filePath + "...");
        ProjectContext context = contextCollector.collectForFile(filePath);

        int fileCount = context.getAllFiles().size();
        System.out.println("✓ Loaded " + fileCount + " file(s) (" + context.getTotalTokens() + " tokens)");

        if (focus != null && !focus.isEmpty()) {
            System.out.println("🎯 Focus: " + focus);
        }
        System.out.println();

        // Step 2: Build prompt
        LlmRequest request = promptBuilder.buildRequest(context);

        // Step 3: Call LLM with streaming
        System.out.println("🤖 Analyzing for refactoring opportunities...");
        System.out.println();

        LlmResponse response = llmClient.sendRequestStreaming(
            request,
            chunk -> System.out.print(chunk)  // Stream to stdout
        );

        // Step 4: Show completion info
        System.out.println();
        System.out.println();
        System.out.println("---");
        System.out.printf("✓ Analysis complete (tokens: %d input + %d output = %d total)%n",
            response.getInputTokens(),
            response.getOutputTokens(),
            response.getTotalTokens()
        );
    }
}
