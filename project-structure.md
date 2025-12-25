# AI Developer Assistant - Project Structure

```
ai-dev-assistant/
├── pom.xml
├── README.md
├── .env.example
└── src/main/java/com/devai/
    ├── Main.java                          # Entry point
    │
    ├── cli/
    │   ├── AiCommand.java                 # Root command (picocli)
    │   ├── ExplainCommand.java            # ai explain <file>
    │   ├── AskCommand.java                # ai ask <question>
    │   └── RefactorCommand.java           # ai refactor <file>
    │
    ├── command/
    │   ├── CommandHandler.java            # Interface
    │   ├── ExplainHandler.java            # Explain logic
    │   ├── AskHandler.java                # Ask logic
    │   └── RefactorHandler.java           # Refactor logic
    │
    ├── context/
    │   ├── ContextCollector.java          # Main orchestrator
    │   ├── FileResolver.java              # Find files in project
    │   ├── DependencyAnalyzer.java        # Parse imports
    │   ├── TokenBudget.java               # Track token usage
    │   └── model/
    │       ├── FileContext.java           # File + metadata
    │       └── ProjectContext.java        # All collected context
    │
    ├── prompt/
    │   ├── PromptBuilder.java             # Interface
    │   ├── SystemPrompts.java             # System prompt templates
    │   ├── ExplainPromptBuilder.java      # Explain-specific
    │   ├── AskPromptBuilder.java          # Ask-specific
    │   └── RefactorPromptBuilder.java     # Refactor-specific
    │
    ├── llm/
    │   ├── LlmClient.java                 # Interface
    │   ├── ClaudeClient.java              # Anthropic API implementation
    │   ├── OpenAiClient.java              # OpenAI API implementation
    │   ├── LlmConfig.java                 # API config from ENV
    │   ├── StreamingHandler.java          # Handle SSE streams
    │   └── model/
    │       ├── LlmRequest.java
    │       └── LlmResponse.java
    │
    └── util/
        ├── FileUtils.java                 # Read files, resolve paths
        ├── TokenEstimator.java            # Estimate token count
        ├── ErrorHandler.java              # Format error messages
        └── Logger.java                    # Simple CLI logging
```

## Module Purposes

### cli/
**WHY**: Decouples user interface from business logic.
- Picocli annotations handle parsing, validation, help text
- Each command is a separate class for clarity
- Main.java wires everything together

### command/
**WHY**: Encapsulates command-specific logic.
- Each handler knows what context it needs
- Easy to add new commands without touching others
- Testable in isolation

### context/
**WHY**: THE CRITICAL MODULE - prevents token explosion.
- ContextCollector orchestrates the collection process
- FileResolver searches project structure
- DependencyAnalyzer parses Java imports to find related files
- TokenBudget enforces hard limits

### prompt/
**WHY**: Separates prompt engineering from code.
- Each command has different prompt needs
- Easy to iterate on prompts without changing logic
- Templates are versionable and testable

### llm/
**WHY**: Isolates unreliable external API.
- Retry logic, rate limiting, error handling
- Support multiple providers (Claude, OpenAI)
- Streaming support for better UX

### util/
**WHY**: Shared utilities to avoid duplication.
- FileUtils: Safe file I/O
- TokenEstimator: Rough token counting (chars/4 heuristic)
- ErrorHandler: Consistent CLI error formatting
