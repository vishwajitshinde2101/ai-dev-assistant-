# Quick Start Guide

Get up and running with AI Developer Assistant in 5 minutes.

---

## Prerequisites

- **Java 17+** installed
- **Maven 3.6+** installed
- **Anthropic API key** (get one at https://console.anthropic.com/)

Check your versions:
```bash
java -version   # Should show 17 or higher
mvn -version    # Should show 3.6 or higher
```

---

## Step 1: Clone and Build

```bash
# Clone the repository
cd /path/to/your/workspace
git clone <repo-url>
cd ai-dev-assistant

# Build the project
chmod +x build.sh
./build.sh
```

You should see:
```
✅ Build complete!
📦 JAR location: target/ai-dev-assistant-1.0.0.jar
```

---

## Step 2: Configure API Key

```bash
# Copy example config
cp .env.example .env

# Edit with your favorite editor
vim .env
# or
nano .env
```

Update these values:
```bash
LLM_PROVIDER=CLAUDE
ANTHROPIC_API_KEY=sk-ant-your-actual-key-here
CLAUDE_MODEL=claude-sonnet-4-5-20250929
MAX_CONTEXT_TOKENS=100000
```

**Save and close the file.**

---

## Step 3: Create Shell Alias

### For Bash (Linux, older macOS):
```bash
echo "alias ai='java -jar $(pwd)/target/ai-dev-assistant-1.0.0.jar'" >> ~/.bashrc
source ~/.bashrc
```

### For Zsh (newer macOS):
```bash
echo "alias ai='java -jar $(pwd)/target/ai-dev-assistant-1.0.0.jar'" >> ~/.zshrc
source ~/.zshrc
```

Test it:
```bash
ai --help
```

You should see the help menu.

---

## Step 4: First Command

Let's explain a file from this project itself:

```bash
ai explain src/main/java/com/devai/Main.java
```

You should see:
```
📁 Loading src/main/java/com/devai/Main.java...
✓ Loaded 1 file(s) (150 tokens)

🤖 Analyzing code...

[Streamed response appears here...]

---
✓ Analysis complete (tokens: 150 input + 800 output = 950 total)
```

---

## Step 5: Try Other Commands

### Explain a complex file
```bash
ai explain src/main/java/com/devai/context/ContextCollector.java
```

### Ask a question
```bash
ai ask "What design patterns are used in this codebase?"
```

### Get refactoring suggestions
```bash
ai refactor src/main/java/com/devai/util/TokenEstimator.java
```

### Focused refactoring
```bash
ai refactor src/main/java/com/devai/llm/ClaudeClient.java --focus security
```

---

## Common Issues

### "API key not configured"
- Check `.env` file exists
- Verify `ANTHROPIC_API_KEY` is set correctly
- No quotes needed around the key

### "Command not found: ai"
- Did you source your shell config? Run `source ~/.bashrc` or `source ~/.zshrc`
- Check alias: `alias ai`
- Try full path: `java -jar target/ai-dev-assistant-1.0.0.jar --help`

### "File not found"
- Use paths relative to current directory
- Or use absolute paths
- Check file exists: `ls src/main/java/com/devai/Main.java`

### Slow responses
- First request is always slower (cold start)
- Large files take longer to process
- Check your internet connection

---

## Next Steps

### Explore the codebase
```bash
# Understand the architecture
ai explain src/main/java/com/devai/context/ContextCollector.java
ai explain src/main/java/com/devai/prompt/ExplainPromptBuilder.java
ai explain src/main/java/com/devai/llm/ClaudeClient.java

# Ask questions
ai ask "How does token budget enforcement work?"
ai ask "What happens when a file is too large?"
```

### Use in your own projects
```bash
cd /path/to/your/java/project

# Explain your code
ai explain src/main/java/com/yourcompany/UserService.java

# Get refactoring suggestions
ai refactor src/main/java/com/yourcompany/AuthService.java --focus security

# Ask questions
ai ask "How does authentication work in this codebase?"
```

### Read the docs
- [README.md](README.md) - Full documentation
- [ARCHITECTURE.md](ARCHITECTURE.md) - Deep dive into system design
- [project-structure.md](project-structure.md) - Module breakdown

---

## Usage Tips

### 1. Use Relative Paths
```bash
# Good
ai explain src/UserService.java

# Also works, but longer
ai explain /full/path/to/project/src/UserService.java
```

### 2. Start with Small Files
```bash
# Start here
ai explain src/Main.java

# Not here
ai explain src/ComplexService.java  # Might hit token limits
```

### 3. Use Focused Refactoring
```bash
# Generic (returns many suggestions)
ai refactor src/AuthService.java

# Focused (targets specific area)
ai refactor src/AuthService.java --focus security
ai refactor src/CacheManager.java --focus performance
```

### 4. Ask Specific Questions
```bash
# Vague
ai ask "How does this work?"

# Specific
ai ask "How is user authentication implemented?"
ai ask "What caching strategy is used?"
```

---

## Understanding Output

### Explain Output
```
This code defines the main entry point for the AI Developer Assistant.
It uses Picocli for command-line parsing and delegates to subcommands.

Key components:
- AiCommand: Root command that shows help if no subcommand provided
- Picocli CommandLine: Handles parsing and routing
- Exit codes: Returns non-zero on errors

Dependencies:
- Picocli library for CLI framework

Design notes:
- Simple delegation pattern - no business logic in Main
- Each command wires its own dependencies (no DI framework)
- Clean separation between CLI layer and business logic
```

### Refactor Output
```
Refactoring Suggestions for ContextCollector.java:

1. CRITICAL: Add null check in loadFile()
   Current code:
   String content = FileUtils.readFile(path);

   Issue: No null check on path parameter
   Fix: Add validation at method start

2. CODE QUALITY: Extract method for dependency loading
   Current: All logic in collectForFile()
   Suggestion: Create private loadDependencies() method
   Benefit: Improved readability and testability

3. PERFORMANCE: Cache file contents
   Current: Re-reads files on every request
   Suggestion: Add in-memory cache with LRU eviction
   Benefit: Faster repeated analysis of same files
```

---

## Cost Estimation

Typical costs with Claude Sonnet 4.5:

| Operation | Input Tokens | Output Tokens | Cost |
|-----------|--------------|---------------|------|
| Small file explain | 2,000 | 1,000 | ~$0.02 |
| Medium file explain | 10,000 | 2,000 | ~$0.08 |
| Large file explain | 50,000 | 3,000 | ~$0.30 |
| Ask question | 1,000 | 500 | ~$0.01 |

**The token budget prevents runaway costs.**

---

## Customization

### Change Token Budget
Edit `.env`:
```bash
MAX_CONTEXT_TOKENS=50000  # Smaller (cheaper, less context)
MAX_CONTEXT_TOKENS=200000 # Larger (more expensive, more context)
```

### Change Model
Edit `.env`:
```bash
# Use Claude Opus (more capable, more expensive)
CLAUDE_MODEL=claude-opus-4-5-20251101

# Use Claude Haiku (faster, cheaper, less capable)
CLAUDE_MODEL=claude-3-5-haiku-20241022
```

### Use OpenAI (Future)
```bash
LLM_PROVIDER=OPENAI
OPENAI_API_KEY=sk-your-key
OPENAI_MODEL=gpt-4-turbo-preview
```

---

## Building for Distribution

### Create standalone JAR
```bash
mvn clean package
```

JAR location: `target/ai-dev-assistant-1.0.0.jar`

### Share with team
```bash
# Copy JAR to shared location
cp target/ai-dev-assistant-1.0.0.jar /shared/tools/

# Team members create alias
alias ai='java -jar /shared/tools/ai-dev-assistant-1.0.0.jar'

# Each user needs their own .env with API key
```

---

## Support

### Get Help
```bash
ai --help           # Show all commands
ai explain --help   # Command-specific help
ai ask --help
ai refactor --help
```

### Debug Issues
```bash
# Verbose output (if implemented)
ai explain src/Main.java --verbose

# Check configuration
cat .env

# Check Java version
java -version

# Check JAR exists
ls -lh target/ai-dev-assistant-1.0.0.jar
```

---

## What's Next?

1. **Integrate into your workflow**
   - Use before code reviews
   - Explain unfamiliar code
   - Get refactoring ideas

2. **Explore advanced features** (when implemented)
   - Multiple file analysis
   - Conversation history
   - Custom prompts

3. **Contribute**
   - Report issues
   - Suggest features
   - Submit PRs

---

**You're ready to go! Start analyzing your code with AI assistance.**

```bash
ai explain src/YourFile.java
```
