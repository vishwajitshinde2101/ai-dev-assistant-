package com.devai.context;

import com.devai.context.model.FileContext;
import com.devai.context.model.ProjectContext;
import com.devai.util.FileUtils;
import com.devai.util.TokenEstimator;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

/**
 * Collects relevant code context for LLM requests.
 *
 * WHY: This is the ORCHESTRATOR that prevents token explosion.
 *
 * STRATEGY:
 * 1. Always include target file (highest priority)
 * 2. Find dependencies via import analysis
 * 3. Add dependencies in order until budget exhausted
 * 4. Truncate if needed to stay within budget
 *
 * CRITICAL: This class is the difference between a $0.10 request and a $10 request.
 */
public class ContextCollector {

    private final FileResolver fileResolver;
    private final DependencyAnalyzer dependencyAnalyzer;
    private final TokenBudget tokenBudget;

    public ContextCollector(Path projectRoot, int maxTokens) {
        this.fileResolver = new FileResolver(projectRoot);
        this.dependencyAnalyzer = new DependencyAnalyzer(projectRoot);
        this.tokenBudget = TokenBudget.standard(maxTokens);
    }

    /**
     * Collect context for a file-based command (explain, refactor).
     *
     * @param filePath Path to target file
     * @return Project context with target file and dependencies
     */
    public ProjectContext collectForFile(String filePath) throws IOException {
        Path targetPath = fileResolver.resolve(filePath);
        fileResolver.validatePath(targetPath);

        ProjectContext.Builder builder = new ProjectContext.Builder()
            .projectRoot(fileResolver.getProjectRoot());

        // Step 1: Add target file (always included)
        FileContext targetFile = loadFile(targetPath, FileContext.Priority.TARGET);
        if (!tokenBudget.consume(targetFile.getTokenCount())) {
            // Target file alone exceeds budget - truncate it
            String truncated = TokenEstimator.truncate(
                targetFile.getContent(),
                tokenBudget.getAvailable()
            );
            targetFile = new FileContext(
                targetPath,
                truncated,
                TokenEstimator.estimate(truncated),
                FileContext.Priority.TARGET
            );
            tokenBudget.consume(targetFile.getTokenCount());
        }
        builder.targetFile(targetFile);

        // Step 2: Add dependencies (if budget allows)
        try {
            List<Path> dependencies = dependencyAnalyzer.findDependencies(targetPath);
            for (Path depPath : dependencies) {
                FileContext depFile = loadFile(depPath, FileContext.Priority.DIRECT);

                if (tokenBudget.canAdd(depFile.getContent())) {
                    builder.addRelatedFile(depFile);
                    tokenBudget.consume(depFile.getTokenCount());
                } else {
                    // Budget exhausted - stop adding files
                    System.err.println("⚠️  Token budget exhausted. Skipping remaining dependencies.");
                    break;
                }
            }
        } catch (IOException e) {
            // Dependency analysis failed - continue with just target file
            System.err.println("⚠️  Could not analyze dependencies: " + e.getMessage());
        }

        return builder.build();
    }

    /**
     * Collect context for a query-based command (ask).
     *
     * @param query User question
     * @return Project context with query
     */
    public ProjectContext collectForQuery(String query) {
        // For "ask" commands, we don't load specific files
        // The LLM will answer based on general knowledge + query
        // Future: Could do keyword search in codebase here
        return new ProjectContext.Builder()
            .projectRoot(fileResolver.getProjectRoot())
            .userQuery(query)
            .build();
    }

    /**
     * Load file and create FileContext.
     */
    private FileContext loadFile(Path path, FileContext.Priority priority) throws IOException {
        String content = FileUtils.readFile(path);
        int tokens = TokenEstimator.estimate(content);
        return new FileContext(path, content, tokens, priority);
    }

    /**
     * Get current token budget status.
     */
    public TokenBudget getTokenBudget() {
        return tokenBudget;
    }
}
