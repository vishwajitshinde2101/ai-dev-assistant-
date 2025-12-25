package com.devai.util;

/**
 * Estimates token count for text.
 *
 * WHY: LLM APIs charge by token. We must estimate token usage BEFORE making API calls
 * to prevent cost explosions and context overflow.
 *
 * Uses conservative heuristic: ~4 chars per token for code.
 * This is intentionally conservative (real ratio is ~3.5 for English, varies for code).
 */
public class TokenEstimator {

    private static final double CHARS_PER_TOKEN = 4.0;

    /**
     * Estimate tokens for given text.
     *
     * @param text Input text
     * @return Estimated token count
     */
    public static int estimate(String text) {
        if (text == null || text.isEmpty()) {
            return 0;
        }
        return (int) Math.ceil(text.length() / CHARS_PER_TOKEN);
    }

    /**
     * Check if adding text would exceed budget.
     *
     * @param currentTokens Current token count
     * @param additionalText Text to add
     * @param maxTokens Maximum allowed tokens
     * @return true if within budget
     */
    public static boolean canAdd(int currentTokens, String additionalText, int maxTokens) {
        int additional = estimate(additionalText);
        return (currentTokens + additional) <= maxTokens;
    }

    /**
     * Truncate text to fit within token budget.
     *
     * @param text Input text
     * @param maxTokens Maximum tokens
     * @return Truncated text
     */
    public static String truncate(String text, int maxTokens) {
        int estimatedTokens = estimate(text);
        if (estimatedTokens <= maxTokens) {
            return text;
        }

        int maxChars = (int) (maxTokens * CHARS_PER_TOKEN);
        String truncated = text.substring(0, Math.min(maxChars, text.length()));
        return truncated + "\n\n[... truncated due to token limit ...]";
    }
}
