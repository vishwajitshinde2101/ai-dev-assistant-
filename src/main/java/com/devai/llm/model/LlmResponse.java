package com.devai.llm.model;

/**
 * LLM API response.
 *
 * WHY: Encapsulates response data and metadata.
 * Allows for extensibility (usage stats, model info, etc).
 */
public class LlmResponse {

    private final String content;
    private final String model;
    private final int inputTokens;
    private final int outputTokens;
    private final boolean complete;

    public LlmResponse(String content, String model, int inputTokens, int outputTokens, boolean complete) {
        this.content = content;
        this.model = model;
        this.inputTokens = inputTokens;
        this.outputTokens = outputTokens;
        this.complete = complete;
    }

    public String getContent() {
        return content;
    }

    public String getModel() {
        return model;
    }

    public int getInputTokens() {
        return inputTokens;
    }

    public int getOutputTokens() {
        return outputTokens;
    }

    public int getTotalTokens() {
        return inputTokens + outputTokens;
    }

    public boolean isComplete() {
        return complete;
    }

    @Override
    public String toString() {
        return String.format("LlmResponse{model=%s, tokens=%d/%d}",
            model, inputTokens, outputTokens);
    }
}
