package com.devai.cli;

import picocli.CommandLine;
import picocli.CommandLine.Command;

/**
 * Root CLI command.
 *
 * WHY: Picocli uses a tree structure:
 * - AiCommand (root): "ai"
 * - ExplainCommand: "ai explain"
 * - AskCommand: "ai ask"
 * - RefactorCommand: "ai refactor"
 *
 * This class is just the entry point - actual logic is in subcommands.
 */
@Command(
    name = "ai",
    description = "AI Developer Assistant - Analyze and improve your code",
    subcommands = {
        ExplainCommand.class,
        AskCommand.class,
        RefactorCommand.class,
        CommandLine.HelpCommand.class
    },
    mixinStandardHelpOptions = true,
    version = "1.0.0"
)
public class AiCommand implements Runnable {

    @Override
    public void run() {
        // If user runs "ai" without subcommand, show help
        CommandLine.usage(this, System.out);
    }
}
