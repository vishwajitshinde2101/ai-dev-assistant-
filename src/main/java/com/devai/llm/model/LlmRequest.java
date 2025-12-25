package com.devai.llm.model;

/**
 * LLM API request.
 *
 * WHY: Abstracts away provider-specific API differences.
 * Both Claude and OpenAI have similar concepts (system, user messages, max tokens).
 */
public class LlmRequest {

    private final String systemPrompt;
    private final String userPrompt;
    private final int maxTokens;
    private final double temperature;
    private final boolean stream;

    private LlmRequest(Builder builder) {
        this.systemPrompt = builder.systemPrompt;
        this.userPrompt = builder.userPrompt;
        this.maxTokens = builder.maxTokens;
        this.temperature = builder.temperature;
        this.stream = builder.stream;
    }

    public String getSystemPrompt() {
        return systemPrompt;
    }

    public String getUserPrompt() {
        return userPrompt;
    }

    public int getMaxTokens() {
        return maxTokens;
    }

    public double getTemperature() {
        return temperature;
    }

    public boolean isStream() {
        return stream;
    }

    public static class Builder {
        private String systemPrompt = "";
        private String userPrompt;
        private int maxTokens = 4096;
        private double temperature = 0.3;  // Lower = more focused
        private boolean stream = true;     // Stream by default for better UX

        public Builder systemPrompt(String systemPrompt) {
            this.systemPrompt = systemPrompt;
            return this;
        }

        public Builder userPrompt(String userPrompt) {
            this.userPrompt = userPrompt;
            return this;
        }

        public Builder maxTokens(int maxTokens) {
            this.maxTokens = maxTokens;
            return this;
        }

        public Builder temperature(double temperature) {
            this.temperature = temperature;
            return this;
        }

        public Builder stream(boolean stream) {
            this.stream = stream;
            return this;
        }

        public LlmRequest build() {
            if (userPrompt == null || userPrompt.isEmpty()) {
                throw new IllegalArgumentException("User prompt is required");
            }
            return new LlmRequest(this);
        }
    }
}
