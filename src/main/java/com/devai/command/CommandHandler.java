package com.devai.command;

import java.io.IOException;

/**
 * Interface for command handlers.
 *
 * WHY: Each command (explain, ask, refactor) has different logic.
 * This interface defines the contract - makes adding new commands easy.
 *
 * FLOW:
 * CLI → CommandHandler → ContextCollector → PromptBuilder → LlmClient → Output
 */
public interface CommandHandler {

    /**
     * Execute the command.
     *
     * @throws IOException if command execution fails
     */
    void execute() throws IOException;
}
