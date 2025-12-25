package com.devai.context.model;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * All context collected for an AI assistant request.
 *
 * WHY: Encapsulates everything we know about the code:
 * - All files to include in the prompt
 * - Total token usage
 * - Project structure info
 *
 * This object flows through the pipeline: ContextCollector → PromptBuilder → LlmClient
 */
public class ProjectContext {

    private final Path projectRoot;
    private final FileContext targetFile;  // Always present for explain/refactor
    private final List<FileContext> relatedFiles;
    private final int totalTokens;
    private final String userQuery;  // For "ask" commands

    private ProjectContext(Builder builder) {
        this.projectRoot = builder.projectRoot;
        this.targetFile = builder.targetFile;
        this.relatedFiles = builder.relatedFiles;
        this.totalTokens = builder.totalTokens;
        this.userQuery = builder.userQuery;
    }

    public Path getProjectRoot() {
        return projectRoot;
    }

    public FileContext getTargetFile() {
        return targetFile;
    }

    public List<FileContext> getRelatedFiles() {
        return relatedFiles;
    }

    public int getTotalTokens() {
        return totalTokens;
    }

    public String getUserQuery() {
        return userQuery;
    }

    /**
     * Get all files (target + related).
     */
    public List<FileContext> getAllFiles() {
        List<FileContext> all = new ArrayList<>();
        if (targetFile != null) {
            all.add(targetFile);
        }
        all.addAll(relatedFiles);
        return all;
    }

    /**
     * Builder pattern for flexible construction.
     */
    public static class Builder {
        private Path projectRoot;
        private FileContext targetFile;
        private List<FileContext> relatedFiles = new ArrayList<>();
        private int totalTokens = 0;
        private String userQuery;

        public Builder projectRoot(Path projectRoot) {
            this.projectRoot = projectRoot;
            return this;
        }

        public Builder targetFile(FileContext targetFile) {
            this.targetFile = targetFile;
            if (targetFile != null) {
                this.totalTokens += targetFile.getTokenCount();
            }
            return this;
        }

        public Builder addRelatedFile(FileContext file) {
            this.relatedFiles.add(file);
            this.totalTokens += file.getTokenCount();
            return this;
        }

        public Builder userQuery(String query) {
            this.userQuery = query;
            return this;
        }

        public ProjectContext build() {
            return new ProjectContext(this);
        }
    }

    @Override
    public String toString() {
        return String.format("ProjectContext{files=%d, totalTokens=%d}",
            getAllFiles().size(), totalTokens);
    }
}
