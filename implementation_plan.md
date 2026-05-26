# Desktop AI Smart-CLI Search & Code Assistant

A terminal-based (Command Line Interface) tool written in **pure Java** that lets developers interact with an AI model directly from their terminal. Users can feed it local source code files, and the assistant will analyze them — detecting bugs, suggesting refactors, and breaking down time/space complexity.

---

## Resume Bullet Point

> *Engineered a command-line software analysis tool in Core Java; integrated LangChain4j to stream file inputs to an LLM provider, generating real-time code optimization analysis and space/time complexity breakdowns.*

---

## Tech Stack

| Layer | Technology |
|---|---|
| Language | Java 17+ |
| I/O & Data Structures | `java.io`, `java.nio`, `java.util` |
| AI Integration | [LangChain4j](https://github.com/langchain4j/langchain4j) |
| LLM Provider | OpenAI (GPT-4o) or Groq / Google Gemini |
| Build Tool | Maven (`pom.xml`) |
| CLI UX | ANSI escape codes for colored terminal output |

---

## Project Structure

```
JAVACLI/
├── pom.xml
├── implementation_plan.md
└── src/
    └── main/
        └── java/
            └── com/
                └── smartcli/
                    ├── Main.java               # Entry point & CLI loop
                    ├── CommandRouter.java       # Parses & dispatches commands
                    ├── FileLoader.java          # Reads local source files
                    ├── AIService.java           # LangChain4j AI integration
                    ├── PromptBuilder.java       # Constructs system/user prompts
                    └── OutputFormatter.java     # ANSI-colored terminal output
```

---

## Features

| Command | Description |
|---|---|
| `analyze <file>` | Full AI analysis: bugs, style, structure |
| `complexity <file>` | Time & space complexity breakdown per method |
| `bugs <file>` | Targeted bug detection and fix suggestions |
| `optimize <file>` | Suggests algorithmic and code-level optimizations |
| `ask "<question>"` | Free-form AI Q&A (no file required) |
| `help` | Lists all commands |
| `exit` | Exits the CLI |

---

## Proposed Implementation

---

### 1. Maven Project Setup

#### [NEW] `pom.xml`

- Java 17 compiler target
- Dependencies:
  - `dev.langchain4j:langchain4j` (core)
  - `dev.langchain4j:langchain4j-open-ai` (OpenAI provider)
- Maven Shade Plugin to produce a fat JAR (`java -jar smartcli.jar`)

---

### 2. Entry Point & CLI Loop

#### [NEW] `Main.java`

- Prints a welcome banner using ANSI colors
- Runs an infinite `Scanner` loop reading from `System.in`
- Passes each input line to `CommandRouter`
- Handles `exit` gracefully with a goodbye message

```
Welcome to ✦ SmartCLI — AI Code Assistant
------------------------------------------
Type 'help' for available commands.
> _
```

---

### 3. Command Routing

#### [NEW] `CommandRouter.java`

- Parses the raw input string and splits it into a **command** and **argument**
- Dispatches to the correct handler:
  - File-based commands → calls `FileLoader` then `AIService`
  - `ask` command → calls `AIService` directly
  - `help` / `exit` → handled inline
- Returns a `String` response to `Main.java` for display

---

### 4. File I/O

#### [NEW] `FileLoader.java`

- Uses `java.nio.file.Files.readString(Path)` to load a source file
- Validates that:
  - The file path exists
  - It is a readable text file (`.java`, `.py`, `.js`, `.ts`, `.cpp`, etc.)
  - File size does not exceed a safe token threshold (~50 KB)
- Returns the raw file content as a `String`

---

### 5. AI Prompt Construction

#### [NEW] `PromptBuilder.java`

- Contains static factory methods for each analysis mode:
  - `buildComplexityPrompt(String code)`
  - `buildBugPrompt(String code)`
  - `buildOptimizationPrompt(String code)`
  - `buildFullAnalysisPrompt(String code)`
- Each prompt embeds the code inside a structured system message that instructs the LLM to be concise, use markdown formatting, and cite specific line numbers

**Example — Complexity Prompt:**
```
You are an expert Java engineer. Analyze the following code and:
1. Identify each method/function.
2. State its Time Complexity using Big-O notation (e.g., O(N), O(1), O(N log N)).
3. State its Space Complexity.
4. Briefly explain WHY.

Be precise. Reference line numbers where possible.

CODE:
<user code here>
```

---

### 6. AI Service (LangChain4j)

#### [NEW] `AIService.java`

- Initializes a `ChatLanguageModel` via LangChain4j (3-line setup):
  ```java
  ChatLanguageModel model = OpenAiChatModel.builder()
      .apiKey(System.getenv("OPENAI_API_KEY"))
      .modelName("gpt-4o-mini")
      .build();
  ```
- Exposes a single method: `String chat(String prompt)`
- Reads the API key from the **environment variable** `OPENAI_API_KEY` — never hardcoded
- Supports optional streaming via `StreamingChatLanguageModel` for real-time token output

---

### 7. Output Formatting

#### [NEW] `OutputFormatter.java`

- Wraps output in ANSI escape codes for a polished terminal experience:

| Color | Usage |
|---|---|
| Green | Success messages, file loaded |
| Red | Errors, bugs detected |
| Yellow | Warnings, suggestions |
| Cyan | AI response text |
| White | Prompts and dividers |

- Detects if the terminal supports ANSI (falls back to plain text on Windows CMD without ANSI support)
- Formats the AI markdown response with section dividers for readability

---

## Implementation Phases

### Phase 1 — Foundation (Day 1)
- [ ] Initialize Maven project with `pom.xml`
- [ ] Add LangChain4j + OpenAI provider dependency
- [ ] Implement `Main.java` CLI loop with banner
- [ ] Implement `CommandRouter.java` with `help` and `exit`

### Phase 2 — File & AI Core (Day 2)
- [ ] Implement `FileLoader.java` with validation
- [ ] Implement `AIService.java` with LangChain4j
- [ ] Implement `PromptBuilder.java` for all 4 analysis modes
- [ ] Wire `analyze` command end-to-end

### Phase 3 — All Commands & Polish (Day 3)
- [ ] Wire `complexity`, `bugs`, `optimize`, `ask` commands
- [ ] Implement `OutputFormatter.java` with ANSI colors
- [ ] Add error handling (file not found, API errors, empty input)
- [ ] Build fat JAR with Maven Shade Plugin
- [ ] Write `README.md` with setup and usage instructions

---

## Environment Setup

```bash
# Set your LLM provider API key
set OPENAI_API_KEY=sk-...        # Windows CMD
$env:OPENAI_API_KEY="sk-..."    # PowerShell

# Build the project
mvn clean package

# Run the CLI
java -jar target/smartcli-1.0.jar
```

---

## Example Session

```
> analyze src/BubbleSort.java

[OK] Loading file: src/BubbleSort.java
[..] Sending to AI for analysis...

── AI ANALYSIS ──────────────────────────────────────────
  BubbleSort.java

BUGS DETECTED:
  Line 12: Off-by-one error in loop boundary -- use `i < arr.length - 1`

COMPLEXITY:
  bubbleSort()  ->  Time: O(N^2)  |  Space: O(1)

OPTIMIZATION:
  - Add an early-exit flag if no swaps occurred in a pass -> Best case becomes O(N)
  - For larger datasets, consider switching to MergeSort -> O(N log N)
─────────────────────────────────────────────────────────
```

---

## Open Questions

1. **LLM Provider**: Should this use OpenAI (GPT-4o-mini) or a free alternative like **Groq (LLaMA 3)** or **Google Gemini** via LangChain4j? This affects which provider dependency is added to `pom.xml`.

2. **Streaming Output**: Should AI responses print token-by-token (streaming) for a real-time feel, or return the full response at once? Streaming requires `StreamingChatLanguageModel` instead of `ChatLanguageModel`.

3. **File Size Limit**: A 50 KB cap is proposed to avoid exceeding LLM context windows. Is this acceptable, or should we add chunking support for larger files?

---

## Verification Plan

### Build Verification
- `mvn clean package` compiles without errors
- `java -jar target/smartcli-1.0.jar` launches the CLI

### Functional Testing
- Run `analyze` on a known-buggy Java file and verify the AI identifies the bug
- Run `complexity` on a file with `O(N^2)` bubble sort and verify correct output
- Run `ask "What is a HashSet?"` and verify a coherent response
- Test with a non-existent file path and verify the error message

### Manual Demo Files
- Include sample files in `src/test/resources/`:
  - `BubbleSort.java` — for complexity demo
  - `BuggyLinkedList.java` — for bug detection demo
