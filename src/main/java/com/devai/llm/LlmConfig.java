package com.devai.llm;

import io.github.cdimascio.dotenv.Dotenv;

/**
 * LLM configuration from environment variables.
 *
 * WHY: Keep API keys and config out of code.
 * Load from .env file or system environment.
 *
 * SECURITY:
 * - Never log API keys
 * - Never commit .env to git
 * - Fail fast if required config is missing
 */
public class LlmConfig {

    private final String provider;
    private final String apiKey;
    private final String model;
    private final int maxContextTokens;
    private final int timeoutSeconds;

    private LlmConfig(String provider, String apiKey, String model, int maxContextTokens, int timeoutSeconds) {
        this.provider = provider;
        this.apiKey = apiKey;
        this.model = model;
        this.maxContextTokens = maxContextTokens;
        this.timeoutSeconds = timeoutSeconds;
    }

    /**
     * Load configuration from environment.
     */
    public static LlmConfig fromEnvironment() {
        Dotenv dotenv = Dotenv.configure()
            .ignoreIfMissing()
            .load();

        String provider = getEnv(dotenv, "LLM_PROVIDER", "CLAUDE");

        String apiKey;
        String model;

        if ("CLAUDE".equalsIgnoreCase(provider)) {
            apiKey = getEnv(dotenv, "ANTHROPIC_API_KEY", null);
            model = getEnv(dotenv, "CLAUDE_MODEL", "claude-sonnet-4-5-20250929");
        } else if ("OPENAI".equalsIgnoreCase(provider)) {
            apiKey = getEnv(dotenv, "OPENAI_API_KEY", null);
            model = getEnv(dotenv, "OPENAI_MODEL", "gpt-4-turbo-preview");
        } else {
            throw new IllegalArgumentException("Unknown LLM provider: " + provider);
        }

        if (apiKey == null || apiKey.isEmpty()) {
            throw new IllegalStateException("API key not configured. Check your .env file.");
        }

        int maxTokens = Integer.parseInt(getEnv(dotenv, "MAX_CONTEXT_TOKENS", "100000"));
        int timeout = Integer.parseInt(getEnv(dotenv, "API_TIMEOUT_SECONDS", "60"));

        return new LlmConfig(provider, apiKey, model, maxTokens, timeout);
    }

    private static String getEnv(Dotenv dotenv, String key, String defaultValue) {
        String value = dotenv.get(key);
        if (value == null) {
            value = System.getenv(key);
        }
        return value != null ? value : defaultValue;
    }

    public String getProvider() {
        return provider;
    }

    public String getApiKey() {
        return apiKey;
    }

    public String getModel() {
        return model;
    }

    public int getMaxContextTokens() {
        return maxContextTokens;
    }

    public int getTimeoutSeconds() {
        return timeoutSeconds;
    }

    public boolean isClaudeProvider() {
        return "CLAUDE".equalsIgnoreCase(provider);
    }

    public boolean isOpenAiProvider() {
        return "OPENAI".equalsIgnoreCase(provider);
    }
}
