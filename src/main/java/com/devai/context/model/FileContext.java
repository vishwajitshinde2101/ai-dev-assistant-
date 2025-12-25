package com.devai.context.model;

import java.nio.file.Path;

/**
 * Represents a source file with its content and metadata.
 *
 * WHY: We need to track not just the file content, but also:
 * - Its path (for prompt context)
 * - Token count (for budget enforcement)
 * - Priority (target file vs dependency)
 */
public class FileContext {

    private final Path path;
    private final String content;
    private final int tokenCount;
    private final Priority priority;

    public enum Priority {
        TARGET,     // The main file being analyzed
        DIRECT,     // Direct dependency (imported by target)
        TRANSITIVE  // Transitive dependency (imported by direct)
    }

    public FileContext(Path path, String content, int tokenCount, Priority priority) {
        this.path = path;
        this.content = content;
        this.tokenCount = tokenCount;
        this.priority = priority;
    }

    public Path getPath() {
        return path;
    }

    public String getContent() {
        return content;
    }

    public int getTokenCount() {
        return tokenCount;
    }

    public Priority getPriority() {
        return priority;
    }

    /**
     * Get relative path from project root for cleaner prompts.
     */
    public String getRelativePath(Path projectRoot) {
        return projectRoot.relativize(path).toString();
    }

    @Override
    public String toString() {
        return String.format("FileContext{path=%s, tokens=%d, priority=%s}",
            path.getFileName(), tokenCount, priority);
    }
}
