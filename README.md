# AI Developer Assistant

A production-quality CLI tool for analyzing Java codebases using LLMs (Claude/OpenAI).

## Design Philosophy

**Context is expensive. Token management is critical.**

This tool is built on three core principles:

1. **Token Budget Enforcement** - Never send entire repositories. Load only what matters.
2. **Clean Architecture** - Each module has one job. Easy to test, extend, and understand.
3. **Practical First** - No over-engineering. MVP features that work reliably.

---

## Quick Start

### 1. Installation

```bash
# Clone and build
git clone <repo-url>
cd ai-dev-assistant
mvn clean package

# Create executable alias (add to ~/.bashrc or ~/.zshrc)
alias ai='java -jar /path/to/ai-dev-assistant/target/ai-dev-assistant-1.0.0.jar'
```

### 2. Configuration

```bash
# Copy example config
cp .env.example .env

# Edit .env with your API key
vim .env
```

Example `.env`:
```bash
LLM_PROVIDER=CLAUDE
ANTHROPIC_API_KEY=sk-ant-xxxxx
CLAUDE_MODEL=claude-sonnet-4-5-20250929
MAX_CONTEXT_TOKENS=100000
```

### 3. Usage

```bash
# Explain a file
ai explain src/UserService.java

# Ask a question
ai ask "How does authentication work?"

# Get refactoring suggestions
ai refactor src/AuthService.java --focus security

# Help
ai --help
```

---

## Architecture

### System Flow

```
User Input
    ↓
[CLI Parser (Picocli)]
    ↓
[Command Handler]
    ↓
[Context Collector] ← Enforces token budget
    ↓
[Prompt Builder]
    ↓
[LLM Client (Claude/OpenAI)] → Streams response
    ↓
Terminal Output
```

### Module Breakdown

#### 1. **cli/** - User Interface Layer
- **WHY**: Separate UI from business logic
- **Responsibility**: Parse commands, validate inputs, wire dependencies
- **Key Classes**:
  - `AiCommand` - Root command
  - `ExplainCommand`, `AskCommand`, `RefactorCommand` - Subcommands

#### 2. **command/** - Command Handlers
- **WHY**: Encapsulate command-specific orchestration
- **Responsibility**: Execute command flow (collect → prompt → call → output)
- **Key Classes**:
  - `ExplainHandler` - Load file + dependencies, explain
  - `AskHandler` - Answer questions
  - `RefactorHandler` - Suggest improvements

#### 3. **context/** - Context Collection (⭐ CRITICAL MODULE)
- **WHY**: Prevent token explosion and API cost disasters
- **Responsibility**:
  - Load target file
  - Find dependencies via import analysis
  - Enforce token budget
  - Truncate if needed
- **Key Classes**:
  - `ContextCollector` - Main orchestrator
  - `DependencyAnalyzer` - Parse Java imports
  - `TokenBudget` - Enforce hard limits
  - `FileResolver` - Resolve user paths

**How It Prevents Token Explosion:**
1. Reserves tokens for response (4k) and prompt template (1k)
2. Loads target file first (highest priority)
3. Finds dependencies via import parsing
4. Adds dependencies until budget exhausted
5. Truncates if target file alone exceeds budget

#### 4. **prompt/** - Prompt Engineering
- **WHY**: Prompts are critical to output quality. Separate for iteration.
- **Responsibility**: Build structured prompts with 3 layers
- **Key Classes**:
  - `SystemPrompts` - Role definitions
  - `ExplainPromptBuilder`, `RefactorPromptBuilder`, `AskPromptBuilder` - Task-specific

**Prompt Structure:**
```
Layer 1: System Prompt
    ↓ Define AI role and behavior rules

Layer 2: Task Prompt
    ↓ Specific instructions (explain/refactor/ask)

Layer 3: Context Prompt
    ↓ Code files + metadata
```

#### 5. **llm/** - LLM API Client
- **WHY**: Isolate unreliable external API. Support multiple providers.
- **Responsibility**:
  - Make API calls with streaming
  - Handle retries, timeouts, errors
  - Abstract provider differences
- **Key Classes**:
  - `LlmClient` - Interface
  - `ClaudeClient` - Anthropic implementation
  - `LlmConfig` - Load API keys from env

#### 6. **util/** - Shared Utilities
- **WHY**: Cross-cutting concerns
- **Key Classes**:
  - `TokenEstimator` - Estimate token count (chars/4 heuristic)
  - `FileUtils` - Safe file I/O
  - `ErrorHandler` - Format CLI errors

---

## Example Prompt

**User runs:** `ai explain src/UserService.java`

**Generated Prompt:**

```
SYSTEM:
You are a senior software engineer performing code analysis.
Focus on: correctness, security, performance, maintainability.
Your task is to EXPLAIN the provided code.

USER:
File: src/main/java/com/example/UserService.java
---
public class UserService {
    private final UserRepository repo;

    public User findById(Long id) {
        return repo.findById(id)
            .orElseThrow(() -> new NotFoundException("User not found"));
    }
}
---

Related Files:

File: src/main/java/com/example/UserRepository.java
---
public interface UserRepository extends JpaRepository<User, Long> {
}
---

File: src/main/java/com/example/User.java
---
@Entity
public class User {
    @Id private Long id;
    private String email;
}
---

Please explain this code.
```

**Response streams to terminal in real-time.**

---

## Token Management Strategy

### Problem
- Repository: 50,000 lines of code
- If sent to LLM: ~500,000 tokens
- Cost: ~$5-10 per request
- Context limit: Most models max at 200k tokens

### Solution
1. **Hard Budget**: Configure MAX_CONTEXT_TOKENS (default: 100k)
2. **Reserve Tokens**:
   - Response: 4,096 tokens
   - Prompt template: 1,000 tokens
   - Available for code: ~95k tokens
3. **Prioritize**:
   - Target file: Always included (truncated if too large)
   - Direct dependencies: Added until budget exhausted
   - Transitive dependencies: Not included (too deep)
4. **Truncate**: If target file alone exceeds budget, truncate with warning

### Example
```
Budget: 100,000 tokens
Reserved: 5,096 tokens
Available: 94,904 tokens

Target file: UserService.java (2,000 tokens) ✓
Dependency 1: UserRepository.java (500 tokens) ✓
Dependency 2: User.java (800 tokens) ✓
Dependency 3: BaseEntity.java (400 tokens) ✓
...
Dependency 20: SomeHelper.java (1,000 tokens) ✗ Budget exhausted

Final: 4 files, 3,700 tokens used
```

---

## Security

### API Key Management
- ✅ Keys in `.env` only (never in code)
- ✅ `.env` in `.gitignore`
- ✅ Load from environment variables
- ❌ Never log prompts or API keys

### File Access
- ✅ Path validation (prevent traversal)
- ✅ Explicit user action required
- ✅ Files must be within project boundaries

---

## Extending the Tool

### Adding a New Command

1. Create handler in `command/`:
```java
public class ReviewHandler implements CommandHandler {
    @Override
    public void execute() throws IOException {
        // Your logic
    }
}
```

2. Create CLI command in `cli/`:
```java
@Command(name = "review", description = "Review code for issues")
public class ReviewCommand implements Runnable {
    @Parameters(index = "0")
    private String filePath;

    @Override
    public void run() {
        // Wire dependencies and call handler
    }
}
```

3. Add to `AiCommand` subcommands list.

### Adding OpenAI Support

1. Implement `OpenAiClient implements LlmClient`
2. Update `LlmConfig` to support OpenAI
3. Update CLI commands to choose provider

---

## Next Steps (Post-MVP)

### High-Priority Enhancements
1. **OpenAI Support** - Add `OpenAiClient` implementation
2. **Better Dependency Analysis** - Use JavaParser for AST-based analysis
3. **Keyword Search** - For "ask" command, search codebase for relevant files
4. **Caching** - Cache file contents to avoid re-reading
5. **Parallel Loading** - Load dependencies concurrently

### Medium-Priority
6. **Config File** - Support `.aiconfig.json` for project-specific settings
7. **Ignore Patterns** - Respect `.gitignore`, add `.aiignore`
8. **Multiple Files** - `ai explain src/**/*.java`
9. **Output Formats** - `--output json` or `--output markdown`
10. **Interactive Mode** - Multi-turn conversations

### Advanced Features (Future)
11. **Local Models** - Support Ollama/LLaMA
12. **Memory/History** - Remember past interactions
13. **Code Editing** - Apply refactoring suggestions automatically
14. **Plugin System** - Custom commands and prompt templates
15. **IDE Integration** - VSCode/IntelliJ plugins

---

## Building and Testing

### Build
```bash
mvn clean package
```

### Run
```bash
java -jar target/ai-dev-assistant-1.0.0.jar explain src/Main.java
```

### Test
```bash
# Explain a file
ai explain src/main/java/com/devai/Main.java

# Ask a question
ai ask "What design patterns are used in this codebase?"

# Refactor with focus
ai refactor src/main/java/com/devai/context/ContextCollector.java --focus performance
```

---

## Troubleshooting

### "API key not configured"
- Check `.env` file exists
- Verify `ANTHROPIC_API_KEY` or `OPENAI_API_KEY` is set
- Try setting as system environment variable

### "Token limit exceeded"
- File too large for budget
- Reduce `MAX_CONTEXT_TOKENS` in `.env`
- Or split large files

### "File not found"
- Use relative paths from project root
- Or absolute paths
- Check file exists: `ls <path>`

### Slow responses
- Large files increase prompt size
- Streaming should show progress
- Check network connection

---

## Design Decisions

### Why No Spring Boot?
- **Overhead**: Spring adds ~50MB and startup time
- **Complexity**: DI not needed for simple CLI
- **MVP First**: Can add later if needed

### Why Token Estimation (chars/4)?
- **Fast**: No external tokenizer needed
- **Good Enough**: ~80% accurate for code
- **Conservative**: Overestimates to be safe
- **Upgrade Path**: Can add tiktoken later

### Why Dependency Analysis vs Full Codebase?
- **Cost**: Sending 50k LOC = $10/request
- **Relevance**: Most code is irrelevant
- **Focus**: Import-based gives 90% of needed context
- **Performance**: Fast analysis vs indexing entire repo

### Why Streaming?
- **UX**: User sees progress immediately
- **Perceived Speed**: Feels faster even if same latency
- **Cancellation**: Can Ctrl+C early if output is wrong

---

## Contributing

**Philosophy**: Practical over perfect. MVP over completeness.

1. Keep modules focused (single responsibility)
2. Don't over-engineer
3. Token budget is sacred - never bypass it
4. Add tests for new features
5. Document WHY, not just WHAT

---

## License

MIT

---

## Credits

Built with:
- [Picocli](https://picocli.info/) - CLI framework
- [OkHttp](https://square.github.io/okhttp/) - HTTP client
- [Jackson](https://github.com/FasterXML/jackson) - JSON parsing
- [Anthropic Claude](https://www.anthropic.com/) - LLM API

---

**Remember: Context is expensive. Budget carefully.**
