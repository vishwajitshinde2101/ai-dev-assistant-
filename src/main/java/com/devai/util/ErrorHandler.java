package com.devai.util;

/**
 * Formats error messages for CLI output.
 *
 * WHY: Consistent, user-friendly error messages without stack trace spam.
 * Makes the CLI feel polished and professional.
 */
public class ErrorHandler {

    private static final String ERROR_PREFIX = "❌ Error: ";
    private static final String WARNING_PREFIX = "⚠️  Warning: ";

    /**
     * Format error message for CLI output.
     *
     * @param message Error message
     * @return Formatted error
     */
    public static String formatError(String message) {
        return ERROR_PREFIX + message;
    }

    /**
     * Format error from exception.
     *
     * @param e Exception
     * @return Formatted error
     */
    public static String formatError(Exception e) {
        String message = e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
        return ERROR_PREFIX + message;
    }

    /**
     * Format warning message.
     *
     * @param message Warning message
     * @return Formatted warning
     */
    public static String formatWarning(String message) {
        return WARNING_PREFIX + message;
    }

    /**
     * Handle file not found error.
     *
     * @param filePath File path that wasn't found
     * @return Formatted error
     */
    public static String fileNotFound(String filePath) {
        return formatError("File not found: " + filePath);
    }

    /**
     * Handle API error.
     *
     * @param statusCode HTTP status code
     * @param message Error message
     * @return Formatted error
     */
    public static String apiError(int statusCode, String message) {
        return formatError(String.format("API request failed [%d]: %s", statusCode, message));
    }

    /**
     * Handle token limit error.
     *
     * @param required Required tokens
     * @param available Available tokens
     * @return Formatted error
     */
    public static String tokenLimitExceeded(int required, int available) {
        return formatError(String.format(
            "Token limit exceeded. Required: %d, Available: %d. Try using a smaller file or fewer dependencies.",
            required, available
        ));
    }

    /**
     * Handle missing configuration.
     *
     * @param configName Name of missing config
     * @return Formatted error
     */
    public static String missingConfig(String configName) {
        return formatError(String.format(
            "Missing configuration: %s. Check your .env file.",
            configName
        ));
    }
}
