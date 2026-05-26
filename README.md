# ✦ SmartCLI — AI Code Assistant

A terminal-based (CLI) tool written in **pure Java** that lets you interact with an AI model right from your terminal. Feed it local code files, and it will analyze them — detecting bugs, suggesting refactors, and breaking down time/space complexity.

> **Resume Bullet:** *Engineered a command-line software analysis tool in Core Java; integrated LangChain4j to stream file inputs to an LLM provider, generating real-time code optimization analysis and space/time complexity breakdowns.*

---

## Features

| Command | Description |
|---|---|
| `analyze <file>` | Full AI analysis: bugs, style, structure |
| `complexity <file>` | Time & space complexity breakdown per method |
| `bugs <file>` | Targeted bug detection and fix suggestions |
| `optimize <file>` | Suggests algorithmic and code-level optimizations |
| `ask "<question>"` | Free-form AI Q&A (no file required) |
| `help` | Lists all available commands |
| `exit` | Exits SmartCLI |

---

## Tech Stack

- **Language:** Java 17+
- **AI Integration:** [LangChain4j](https://github.com/langchain4j/langchain4j)
- **LLM Provider:** OpenAI (GPT-4o-mini)
- **Build Tool:** Maven
- **I/O:** `java.nio.file`, `java.io`
- **CLI UX:** ANSI escape codes for colored output

---

## Prerequisites

- **Java 17** or later (`java --version`)
- **Maven 3.8+** (`mvn --version`)
- An **OpenAI API key** (get one at [platform.openai.com](https://platform.openai.com))

---

## Quick Start

### 1. Set your API key

```powershell
# PowerShell
$env:OPENAI_API_KEY="sk-your-key-here"
```

```cmd
# Windows CMD
set OPENAI_API_KEY=sk-your-key-here
```

```bash
# Linux / macOS
export OPENAI_API_KEY="sk-your-key-here"
```

### 2. Build the project

```bash
mvn clean package
```

### 3. Run SmartCLI

```bash
java -jar target/smartcli-1.0.jar
```

---

## Example Session

```
  ╔══════════════════════════════════════════════════╗
  ║                                                  ║
  ║       ✦  SmartCLI — AI Code Assistant  ✦         ║
  ║                                                  ║
  ╚══════════════════════════════════════════════════╝
        Analyze · Debug · Optimize — from your terminal

  Type 'help' for available commands.

  ❯ analyze src/test/resources/BubbleSort.java

  ⏳ Loading file: src/test/resources/BubbleSort.java
  ✔ File loaded successfully (1234 chars)
  ⏳ Sending to AI for analyze analysis...

  ────────────────────────────────────────────────────────────
  AI RESPONSE
  ────────────────────────────────────────────────────────────
  **BUGS DETECTED:**
  - Line 14: Off-by-one error — inner loop should use `j < n - i - 1`
  - Line 40: No empty array check in `findMax()`

  **COMPLEXITY:**
  | Method         | Time   | Space |
  |----------------|--------|-------|
  | bubbleSort()   | O(N²)  | O(1)  |
  | linearSearch() | O(N)   | O(1)  |
  | findMax()      | O(N)   | O(1)  |
  ────────────────────────────────────────────────────────────

  ❯ ask "What is the difference between a HashMap and a TreeMap?"
  ...

  ❯ exit

  ✦ Goodbye! Happy coding. ✦
```

---

## Project Structure

```
JAVACLI/
├── pom.xml                          # Maven build config
├── README.md
├── implementation_plan.md
└── src/
    ├── main/java/com/smartcli/
    │   ├── Main.java                # Entry point & REPL loop
    │   ├── CommandRouter.java       # Parses & dispatches commands
    │   ├── FileLoader.java          # Reads & validates source files
    │   ├── AIService.java           # LangChain4j AI integration
    │   ├── PromptBuilder.java       # Constructs LLM prompts
    │   └── OutputFormatter.java     # ANSI-colored terminal output
    └── test/resources/
        ├── BubbleSort.java          # Demo: complexity analysis
        └── BuggyLinkedList.java     # Demo: bug detection
```

---

## Configuration

| Env Variable | Required | Description |
|---|---|---|
| `OPENAI_API_KEY` | ✅ | Your OpenAI API key |

The model defaults to `gpt-4o-mini`. To change it, modify the `modelName` in [AIService.java](src/main/java/com/smartcli/AIService.java).

---

## Supported File Types

`.java`, `.py`, `.js`, `.ts`, `.jsx`, `.tsx`, `.cpp`, `.c`, `.h`, `.hpp`, `.cs`, `.go`, `.rs`, `.rb`, `.php`, `.swift`, `.kt`, `.scala`, `.sql`, `.sh`, `.bat`, `.html`, `.css`, `.xml`, `.json`, `.yaml`, `.yml`, `.md`, `.txt`

**File size limit:** 50 KB (to stay within LLM context window limits).

---

## License

MIT
