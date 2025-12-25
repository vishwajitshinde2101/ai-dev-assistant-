package com.devai;

import com.devai.cli.AiCommand;
import picocli.CommandLine;

/**
 * Main entry point for AI Developer Assistant.
 *
 * WHY: Keep it simple.
 * - Picocli handles all parsing and routing
 * - Each command wires its own dependencies
 * - No DI framework needed for MVP
 */
public class Main {

    public static void main(String[] args) {
        int exitCode = new CommandLine(new AiCommand()).execute(args);
        System.exit(exitCode);
    }
}
