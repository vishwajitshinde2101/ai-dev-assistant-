package com.devai.cli;

import com.devai.command.AskHandler;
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
 * "ai ask" command.
 *
 * USAGE:
 *   ai ask "How does authentication work?"
 *   ai ask "What design patterns are used?"
 */
@Command(
    name = "ask",
    description = "Ask a question about your code",
    mixinStandardHelpOptions = true
)
public class AskCommand implements Runnable {

    @Parameters(
        index = "0",
        description = "Question to ask"
    )
    private String question;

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
            AskHandler handler = new AskHandler(question, contextCollector, llmClient);
            handler.execute();

        } catch (Exception e) {
            System.err.println(ErrorHandler.formatError(e));
            System.exit(1);
        }
    }
}
