package com.devai.cli;

import com.devai.command.ExplainHandler;
import com.devai.context.ContextCollector;
import com.devai.llm.ClaudeClient;
import com.devai.llm.LlmClient;
import com.devai.llm.LlmConfig;
import com.devai.util.ErrorHandler;
import com.devai.util.FileUtils;
import picocli.CommandLine.Command;
import picocli.CommandLine.Parameters;

import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * "ai explain" command.
 *
 * USAGE:
 *   ai explain src/UserService.java
 *   ai explain UserService.java
 */
@Command(
    name = "explain",
    description = "Explain how a code file works",
    mixinStandardHelpOptions = true
)
public class ExplainCommand implements Runnable {

    @Parameters(
        index = "0",
        description = "Path to file to explain"
    )
    private String filePath;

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
            ExplainHandler handler = new ExplainHandler(filePath, contextCollector, llmClient);
            handler.execute();

        } catch (Exception e) {
            System.err.println(ErrorHandler.formatError(e));
            System.exit(1);
        }
    }
}
