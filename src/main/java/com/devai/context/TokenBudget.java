package com.devai.context;

import com.devai.util.TokenEstimator;

/**
 * Enforces token budget limits during context collection.
 *
 * WHY: THE MOST CRITICAL CLASS IN THE SYSTEM.
 * Without this, we'd send entire repositories to the LLM, causing:
 * - Massive API costs
 * - Context overflow errors
 * - Slow response times
 *
 * This class is the gatekeeper that prevents token explosion.
 */
public class TokenBudget {

    private final int maxTokens;
    private final int reservedForResponse;
    private final int reservedForPrompt;
    private int usedTokens;

    /**
     * Create a token budget.
     *
     * @param maxTokens Total token budget (from config)
     * @param reservedForResponse Tokens reserved for LLM response
     * @param reservedForPrompt Tokens reserved for prompt template
     */
    public TokenBudget(int maxTokens, int reservedForResponse, int reservedForPrompt) {
        this.maxTokens = maxTokens;
        this.reservedForResponse = reservedForResponse;
        this.reservedForPrompt = reservedForPrompt;
        this.usedTokens = 0;
    }

    /**
     * Default budget for standard use.
     */
    public static TokenBudget standard(int maxContextTokens) {
        return new TokenBudget(
            maxContextTokens,
            4096,   // Reserve 4k for response
            1000    // Reserve 1k for prompt template
        );
    }

    /**
     * Get available tokens for context.
     */
    public int getAvailable() {
        int available = maxTokens - reservedForResponse - reservedForPrompt - usedTokens;
        return Math.max(0, available);
    }

    /**
     * Check if we can add text within budget.
     */
    public boolean canAdd(String text) {
        int tokens = TokenEstimator.estimate(text);
        return tokens <= getAvailable();
    }

    /**
     * Consume tokens from budget.
     *
     * @param text Text being added
     * @return true if successful, false if over budget
     */
    public boolean consume(String text) {
        int tokens = TokenEstimator.estimate(text);
        if (tokens > getAvailable()) {
            return false;
        }
        usedTokens += tokens;
        return true;
    }

    /**
     * Consume tokens by count.
     */
    public boolean consume(int tokens) {
        if (tokens > getAvailable()) {
            return false;
        }
        usedTokens += tokens;
        return true;
    }

    /**
     * Get total used tokens.
     */
    public int getUsed() {
        return usedTokens;
    }

    /**
     * Get max tokens.
     */
    public int getMax() {
        return maxTokens;
    }

    /**
     * Get usage percentage.
     */
    public double getUsagePercent() {
        int totalAvailable = maxTokens - reservedForResponse - reservedForPrompt;
        return (double) usedTokens / totalAvailable * 100.0;
    }

    @Override
    public String toString() {
        return String.format("TokenBudget{used=%d, available=%d, total=%d (%.1f%%)}",
            usedTokens, getAvailable(), maxTokens, getUsagePercent());
    }
}
