package com.devai.command;

import com.devai.context.ContextCollector;
import com.devai.context.model.ProjectContext;
import com.devai.llm.LlmClient;
import com.devai.llm.model.LlmRequest;
import com.devai.llm.model.LlmResponse;
import com.devai.prompt.AskPromptBuilder;
import com.devai.prompt.PromptBuilder;

import java.io.IOException;

/**
 * Handler for "ask" command.
 *
 * DIFFERENT FROM EXPLAIN:
 * - User provides a question, not a file path
 * - No context collection (for MVP - could add keyword search later)
 * - More conversational
 */
public class AskHandler implements CommandHandler {

    private final String question;
    private final ContextCollector contextCollector;
    private final LlmClient llmClient;
    private final PromptBuilder promptBuilder;

    public AskHandler(String question, ContextCollector contextCollector, LlmClient llmClient) {
        this.question = question;
        this.contextCollector = contextCollector;
        this.llmClient = llmClient;
        this.promptBuilder = new AskPromptBuilder();
    }

    @Override
    public void execute() throws IOException {
        // Step 1: Create context with query (no file loading for MVP)
        ProjectContext context = contextCollector.collectForQuery(question);

        // Step 2: Build prompt
        LlmRequest request = promptBuilder.buildRequest(context);

        // Step 3: Call LLM with streaming
        System.out.println("🤖 Thinking...");
        System.out.println();

        LlmResponse response = llmClient.sendRequestStreaming(
            request,
            chunk -> System.out.print(chunk)  // Stream to stdout
        );

        // Step 4: Show completion info
        System.out.println();
        System.out.println();
        System.out.println("---");
        System.out.printf("✓ Response complete (tokens: %d input + %d output = %d total)%n",
            response.getInputTokens(),
            response.getOutputTokens(),
            response.getTotalTokens()
        );
    }
}
