package com.devai.cli;

import com.devai.command.RefactorHandler;
import com.devai.context.ContextCollector;
import com.devai.llm.ClaudeClient;
import com.devai.llm.LlmClient;
import com.devai.llm.LlmConfig;
import com.devai.util.ErrorHandler;
import com.devai.util.FileUtils;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;

import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * "ai refactor" command.
 *
 * USAGE:
 *   ai refactor src/AuthService.java
 *   ai refactor src/AuthService.java --focus security
 *   ai refactor PaymentHandler.java --focus performance
 */
@Command(
    name = "refactor",
    description = "Suggest refactoring improvements for code",
    mixinStandardHelpOptions = true
)
public class RefactorCommand implements Runnable {

    @Parameters(
        index = "0",
        description = "Path to file to analyze"
    )
    private String filePath;

    @Option(
        names = {"--focus", "-f"},
        description = "Focus area (e.g., security, performance, readability)"
    )
    private String focus;

    @Override
    public void run() {
        try {
            // Load configuration
            LlmConfig config = LlmConfig.fromEnvironment();

            // Initialize components
            Path projectRoot = FileUtils.findProjectRoot(Paths.get("."));
            ContextCollector contextCollector = new ContextCollector(projectRoot, config.getMaxContextTokens());
            LlmClient llmClient = new ClaudeClient(config);

            // Execute command
            RefactorHandler handler = new RefactorHandler(filePath, focus, contextCollector, llmClient);
            handler.execute();

        } catch (Exception e) {
            System.err.println(ErrorHandler.formatError(e));
            System.exit(1);
        }
    }
}
