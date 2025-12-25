# Architecture Deep Dive

## System Overview

```
┌─────────────────────────────────────────────────────────────┐
│                        User Terminal                         │
└─────────────────────────────────────────────────────────────┘
                            ▲ │
                            │ │
                            │ ▼
┌─────────────────────────────────────────────────────────────┐
│                     CLI Layer (Picocli)                      │
│  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐      │
│  │ExplainCommand│  │ AskCommand   │  │RefactorCmd   │      │
│  └──────────────┘  └──────────────┘  └──────────────┘      │
└─────────────────────────────────────────────────────────────┘
                            │
                            ▼
┌─────────────────────────────────────────────────────────────┐
│                   Command Handler Layer                      │
│  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐      │
│  │ExplainHandler│  │ AskHandler   │  │RefactorHandler│     │
│  └──────────────┘  └──────────────┘  └──────────────┘      │
└─────────────────────────────────────────────────────────────┘
                            │
                ┌───────────┴───────────┐
                ▼                       ▼
┌──────────────────────────┐  ┌──────────────────────────┐
│   Context Collection     │  │    Prompt Building       │
│  ┌────────────────────┐  │  │  ┌────────────────────┐  │
│  │ContextCollector    │  │  │  │SystemPrompts       │  │
│  │  (Orchestrator)    │  │  │  │                    │  │
│  ├────────────────────┤  │  │  ├────────────────────┤  │
│  │DependencyAnalyzer  │  │  │  │ExplainPromptBuilder│  │
│  │  (Parse imports)   │  │  │  │                    │  │
│  ├────────────────────┤  │  │  ├────────────────────┤  │
│  │FileResolver        │  │  │  │RefactorPromptBuild│  │
│  │  (Find files)      │  │  │  │                    │  │
│  ├────────────────────┤  │  │  ├────────────────────┤  │
│  │TokenBudget         │  │  │  │AskPromptBuilder    │  │
│  │  (Enforce limits)  │  │  │  │                    │  │
│  └────────────────────┘  │  │  └────────────────────┘  │
└──────────────────────────┘  └──────────────────────────┘
                │                       │
                └───────────┬───────────┘
                            ▼
                ┌─────────────────────┐
                │   ProjectContext    │
                │  (All code context) │
                └─────────────────────┘
                            │
                            ▼
                ┌─────────────────────┐
                │    LlmRequest       │
                └─────────────────────┘
                            │
                            ▼
┌─────────────────────────────────────────────────────────────┐
│                      LLM Client Layer                        │
│  ┌──────────────┐           ┌──────────────┐               │
│  │ClaudeClient  │           │OpenAiClient  │  (future)     │
│  │  (SSE stream)│           │              │               │
│  └──────────────┘           └──────────────┘               │
└─────────────────────────────────────────────────────────────┘
                            │
                            ▼
                ┌─────────────────────┐
                │   Anthropic API     │
                │   (Claude Sonnet)   │
                └─────────────────────┘
                            │
                            ▼
                    [Streamed Response]
                            │
                            ▼
┌─────────────────────────────────────────────────────────────┐
│                        User Terminal                         │
└─────────────────────────────────────────────────────────────┘
```

---

## Data Flow: "ai explain UserService.java"

### Step 1: CLI Parsing
```
User: ai explain src/UserService.java
  ↓
Picocli parses: command=explain, filePath=src/UserService.java
  ↓
ExplainCommand.run() invoked
```

### Step 2: Dependency Wiring
```
ExplainCommand creates:
  ├─ LlmConfig (from .env)
  ├─ ContextCollector (with token budget)
  └─ LlmClient (ClaudeClient)
  ↓
Instantiates ExplainHandler
```

### Step 3: Context Collection
```
ExplainHandler.execute()
  ↓
ContextCollector.collectForFile("src/UserService.java")
  ↓
FileResolver.resolve("src/UserService.java")
  → Returns: /project/src/UserService.java
  ↓
Load file contents (3,000 tokens)
  ↓
TokenBudget.consume(3,000) → OK
  ↓
DependencyAnalyzer.findDependencies()
  → Parses imports
  → Finds: UserRepository.java, User.java, BaseEntity.java
  ↓
For each dependency:
  Load file
  Check TokenBudget.canAdd()
  If YES: Add to context
  If NO: Stop (budget exhausted)
  ↓
Result: ProjectContext with 4 files, 5,200 tokens
```

### Step 4: Prompt Building
```
ExplainPromptBuilder.buildRequest(context)
  ↓
Builds system prompt:
  "You are a senior engineer..."
  ↓
Builds user prompt:
  File: src/UserService.java
  ---
  [content]
  ---
  Related Files:
  ...
  Please explain this code.
  ↓
Returns: LlmRequest
```

### Step 5: LLM API Call
```
ClaudeClient.sendRequestStreaming(request, onChunk)
  ↓
Build Claude API JSON:
  {
    "model": "claude-sonnet-4-5-20250929",
    "system": "...",
    "messages": [{"role": "user", "content": "..."}],
    "stream": true
  }
  ↓
POST to https://api.anthropic.com/v1/messages
  ↓
Receive SSE stream:
  data: {"type": "content_block_delta", "delta": {"text": "This"}}
  data: {"type": "content_block_delta", "delta": {"text": " code"}}
  data: {"type": "content_block_delta", "delta": {"text": " defines"}}
  ...
  ↓
For each chunk:
  onChunk("This")  → Print to terminal
  onChunk(" code") → Print to terminal
  onChunk(" defines") → Print to terminal
  ↓
Stream complete
  ↓
Return: LlmResponse with metadata
```

### Step 6: Output
```
ExplainHandler receives LlmResponse
  ↓
Print completion info:
  "✓ Analysis complete (tokens: 5200 input + 1800 output = 7000 total)"
```

---

## Module Responsibilities

### CLI Layer
**Purpose**: User interface
**Owns**: Command parsing, help text, error formatting
**Doesn't Own**: Business logic, context collection, prompts

### Command Handler Layer
**Purpose**: Orchestration
**Owns**: Flow control (collect → build → call → output)
**Doesn't Own**: How context is collected, how prompts are built

### Context Collection
**Purpose**: Load relevant code within budget
**Owns**: File loading, dependency analysis, token enforcement
**Doesn't Own**: Prompt structure, LLM interaction

### Prompt Building
**Purpose**: Structure prompts for optimal LLM output
**Owns**: System prompts, task instructions, context formatting
**Doesn't Own**: Context collection, API calls

### LLM Client
**Purpose**: Communicate with LLM API
**Owns**: HTTP calls, streaming, retries, error handling
**Doesn't Own**: What to send, how to format prompts

---

## Token Budget Enforcement

### Why It Matters
```
Without Budget:
  User: ai explain UserService.java
  ↓
  Loads entire repository (50,000 files)
  ↓
  500,000 tokens → $5-10 per request
  ↓
  Context overflow → API error
  ↓
  😱

With Budget:
  User: ai explain UserService.java
  ↓
  Budget: 95,000 tokens available
  ↓
  Load UserService.java (3,000 tokens) ✓
  Load UserRepository.java (500 tokens) ✓
  Load User.java (800 tokens) ✓
  Load BaseEntity.java (400 tokens) ✓
  ...
  Load SomeHelper.java (1,000 tokens) ✗ Budget exhausted
  ↓
  Total: 4 files, 4,700 tokens
  ↓
  API call: ~$0.05
  ↓
  ✅
```

### Budget Allocation
```
Total Context Limit: 100,000 tokens

Reserved for Response:    4,096 tokens  (LLM output)
Reserved for Template:    1,000 tokens  (system prompt + instructions)
Reserved for Buffer:        904 tokens  (safety margin)
─────────────────────────────────────
Available for Code:      94,000 tokens
```

### Priority System
1. **Target File** (Priority.TARGET)
   - Always included
   - Truncated if exceeds entire budget

2. **Direct Dependencies** (Priority.DIRECT)
   - Imported by target file
   - Added in order until budget exhausted

3. **Transitive Dependencies** (Priority.TRANSITIVE)
   - Not implemented in MVP
   - Would be imported by dependencies
   - Too deep for initial context

---

## Dependency Analysis Strategy

### Simple Approach (MVP)
```java
import com.example.UserRepository;
import com.example.User;
import java.util.Optional;

public class UserService {
    // ...
}
```

**Analysis:**
1. Regex match: `import\s+([a-zA-Z0-9_.]+);`
2. Extract: `com.example.UserRepository`, `com.example.User`
3. Skip: `java.util.Optional` (standard library)
4. Convert to path: `src/main/java/com/example/UserRepository.java`
5. Check if exists in project
6. Load if found

### Advanced Approach (Future)
Use JavaParser for AST analysis:
- Find method calls → trace to definitions
- Identify interfaces → find implementations
- Detect annotations → include annotation processors
- Analyze inheritance → include parent classes

**Why not MVP?**
- Adds complexity
- Requires JavaParser dependency
- Import-based analysis gives 90% of needed context
- Can upgrade later without architecture changes

---

## Prompt Engineering

### Three-Layer Design

#### Layer 1: System Prompt (Role Definition)
```
Purpose: Define AI behavior and constraints
Constant across all requests of same type

Example:
  "You are a senior software engineer.
   Focus on: correctness, security, performance.
   Be concise and practical."
```

#### Layer 2: Task Prompt (Instructions)
```
Purpose: Specific task to perform
Varies by command (explain vs refactor vs ask)

Example (Explain):
  "Explain this code. Cover:
   1. Purpose
   2. Key logic
   3. Dependencies
   4. Potential issues"

Example (Refactor):
  "Suggest improvements. Focus on:
   1. Critical issues
   2. Code quality
   3. Best practices"
```

#### Layer 3: Context Prompt (Code)
```
Purpose: Provide actual code to analyze
Built from ProjectContext

Example:
  File: src/UserService.java
  ---
  [file contents]
  ---

  Related Files:
  File: src/User.java
  ---
  [file contents]
  ---
```

### Why This Structure?
1. **Separation of Concerns**: Easy to iterate on each layer independently
2. **Testability**: Can test prompt templates without LLM calls
3. **Flexibility**: Different tasks reuse same system prompt
4. **Clarity**: LLM gets clear role → task → context

---

## Error Handling

### Philosophy
**CLI tools should never show stack traces to users.**

### Error Categories

#### 1. User Errors (Recoverable)
```
File not found
  → "❌ Error: File not found: src/Foo.java"

Invalid API key
  → "❌ Error: API key not configured. Check your .env file."

Token overflow
  → "❌ Error: Token limit exceeded. Required: 150000, Available: 95000.
      Try using a smaller file or fewer dependencies."
```

#### 2. API Errors (Transient)
```
Rate limit
  → Retry with exponential backoff

Timeout
  → "❌ Error: API request timed out. Check your connection."

500 error
  → Retry up to 3 times
```

#### 3. System Errors (Unrecoverable)
```
Out of memory
  → "❌ Error: Out of memory. Try reducing MAX_CONTEXT_TOKENS."

Disk full
  → "❌ Error: Cannot write to disk."
```

### Implementation
```java
try {
    handler.execute();
} catch (FileNotFoundException e) {
    System.err.println(ErrorHandler.fileNotFound(path));
    System.exit(1);
} catch (IOException e) {
    System.err.println(ErrorHandler.formatError(e));
    System.exit(1);
}
```

---

## Performance Considerations

### Current Performance
```
File loading:      ~10ms per file
Dependency parse:  ~5ms per file
Prompt building:   ~1ms
API call:          2-10s (streaming)
Total:             ~3-12s for typical request
```

### Optimization Opportunities

#### 1. File Caching
```java
// Cache file contents to avoid re-reading
private final Map<Path, String> fileCache = new HashMap<>();

String getFileContent(Path path) {
    return fileCache.computeIfAbsent(path, FileUtils::readFile);
}
```

#### 2. Parallel Dependency Loading
```java
List<CompletableFuture<FileContext>> futures = dependencies.stream()
    .map(path -> CompletableFuture.supplyAsync(() -> loadFile(path)))
    .collect(Collectors.toList());

List<FileContext> loaded = futures.stream()
    .map(CompletableFuture::join)
    .collect(Collectors.toList());
```

#### 3. Incremental Loading
```java
// Load target file first, show to user
// Load dependencies in background
// Update prompt if more context arrives
```

---

## Testing Strategy

### Unit Tests
```
TokenEstimator
  ✓ estimate() returns reasonable token count
  ✓ truncate() cuts at correct position
  ✓ canAdd() respects budget

DependencyAnalyzer
  ✓ extractImports() finds all imports
  ✓ skipsstd lib imports
  ✓ resolveImportToFile() finds existing files

TokenBudget
  ✓ consume() enforces limits
  ✓ getAvailable() calculates correctly
  ✓ Budget exhaustion prevents further additions
```

### Integration Tests
```
End-to-End Flow
  ✓ ai explain <file> produces output
  ✓ ai ask <question> produces output
  ✓ Token limit enforcement works
  ✓ Missing file shows error
  ✓ Invalid API key shows error
```

### Manual Testing
```bash
# Happy path
ai explain src/UserService.java

# Large file
ai explain src/VeryLargeFile.java  # Should truncate

# Missing file
ai explain src/DoesNotExist.java   # Should error

# No dependencies
ai explain src/Standalone.java     # Should work

# Many dependencies
ai explain src/ComplexService.java # Should stop at budget
```

---

## Security Considerations

### 1. API Key Protection
```
✅ Load from .env file
✅ Never log or print keys
✅ .env in .gitignore
✅ Environment variables as fallback
❌ Never hardcode in code
❌ Never commit .env to repo
```

### 2. Path Traversal Prevention
```java
public static boolean isWithinProject(Path filePath, Path projectRoot) {
    Path normalizedFile = filePath.normalize().toAbsolutePath();
    Path normalizedRoot = projectRoot.normalize().toAbsolutePath();
    return normalizedFile.startsWith(normalizedRoot);
}

// Reject: ../../etc/passwd
// Accept: src/UserService.java
```

### 3. Prompt Injection
**Not a major concern for this use case:**
- We control all prompts (not user-generated)
- User input is file paths (validated)
- Code content is trusted (from their own project)

**Future consideration if adding web scraping or external sources.**

### 4. Data Privacy
```
✅ User code never leaves their machine (except to LLM API)
✅ No telemetry or tracking
✅ Transparent about what's sent to API
❌ Don't send sensitive files (credentials, keys, secrets)
```

---

## Future Architecture Improvements

### 1. Plugin System
```java
interface PromptPlugin {
    String modifyPrompt(String original);
}

// User creates: CustomSecurityPlugin implements PromptPlugin
// Config: plugins=["com.example.CustomSecurityPlugin"]
// System loads and applies at runtime
```

### 2. Multi-Model Support
```java
interface LlmClient {
    LlmResponse send(LlmRequest request);
}

// Implementations:
// - ClaudeClient
// - OpenAiClient
// - OllamaClient (local)
// - GeminiClient

// Config: provider=ollama, model=codellama
```

### 3. Conversation Memory
```java
class ConversationHistory {
    private List<Message> messages = new ArrayList<>();

    void add(String role, String content) {
        messages.add(new Message(role, content));
    }

    LlmRequest buildRequest(String newUserMessage) {
        // Include previous messages for context
    }
}

// Usage: ai ask "how does auth work?"
//        ai ask "what about authorization?" (remembers previous)
```

### 4. Smart Context Selection
```java
interface ContextStrategy {
    List<Path> selectFiles(ProjectContext project, String query);
}

class KeywordSearchStrategy implements ContextStrategy {
    // Search codebase for keywords in query
    // Return most relevant files
}

class SemanticSearchStrategy implements ContextStrategy {
    // Use embeddings to find semantically similar code
}
```

---

## Conclusion

This architecture achieves:

✅ **Token Budget Enforcement** - Never exceed limits
✅ **Clean Separation** - Each module has one job
✅ **Extensibility** - Easy to add commands, providers, strategies
✅ **Testability** - Components can be tested in isolation
✅ **User Experience** - Streaming, clear errors, fast responses
✅ **Security** - API keys protected, paths validated
✅ **Practical** - No over-engineering, MVP-first

**The system is production-ready for MVP use cases.**

Future enhancements can be added incrementally without architectural rewrites.
