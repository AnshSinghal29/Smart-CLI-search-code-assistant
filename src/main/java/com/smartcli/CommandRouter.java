package com.smartcli;

import java.nio.file.Path;
import java.util.List;

/**
 * CommandRouter — Parses raw CLI input and dispatches to the correct handler.
 *
 * Splits user input into a command and an argument, then routes to the
 * appropriate analysis flow (file-based or free-form).
 */
public class CommandRouter {

    /** The AI service instance shared across all commands. */
    private final AIService aiService;

    /**
     * Creates a new CommandRouter with the given AI service.
     *
     * @param aiService the initialized AIService for LLM communication
     */
    public CommandRouter(AIService aiService) {
        this.aiService = aiService;
    }

    /**
     * Routes a raw input line to the appropriate command handler.
     *
     * @param input the raw user input string
     * @return a CommandResult indicating what happened
     */
    public CommandResult route(String input) {
        if (input == null || input.isBlank()) {
            return CommandResult.empty();
        }

        String trimmed = input.trim();
        String[] parts = trimmed.split("\\s+", 2);
        String command = parts[0].toLowerCase();
        String argument = parts.length > 1 ? parts[1].trim() : "";

        return switch (command) {
            case "help"       -> handleHelp();
            case "exit", "quit" -> handleExit();
            case "analyze"    -> handleFileCommand(argument, "analyze");
            case "complexity" -> handleFileCommand(argument, "complexity");
            case "bugs"       -> handleFileCommand(argument, "bugs");
            case "optimize"   -> handleFileCommand(argument, "optimize");
            case "ask"        -> handleAsk(argument);
            case "history"    -> handleHistory();
            default           -> handleUnknown(command);
        };
    }

    // ── Command Handlers ───────────────────────────────────────────────

    private CommandResult handleHelp() {
        OutputFormatter.printHelp();
        return CommandResult.handled();
    }

    private CommandResult handleExit() {
        OutputFormatter.printGoodbye();
        return CommandResult.exit();
    }

    /**
     * Handles file-based commands: loads the file, builds the appropriate prompt,
     * sends it to the AI, and displays the response.
     */
    private CommandResult handleFileCommand(String filePath, String mode) {
        // Validate argument
        if (filePath.isEmpty()) {
            OutputFormatter.error("Missing file path. Usage: " + mode + " <file>");
            return CommandResult.handled();
        }

        // 1. Load the file
        OutputFormatter.status("Loading file: " + filePath);
        String code;
        try {
            code = FileLoader.load(filePath);
        } catch (FileLoader.FileLoadException e) {
            OutputFormatter.error(e.getMessage());
            return CommandResult.handled();
        }
        OutputFormatter.success("File loaded successfully (" + code.length() + " chars)");

        // 2. Build the prompt
        String fileName = Path.of(filePath).getFileName().toString();
        String prompt = switch (mode) {
            case "analyze"    -> PromptBuilder.buildFullAnalysisPrompt(fileName, code);
            case "complexity" -> PromptBuilder.buildComplexityPrompt(fileName, code);
            case "bugs"       -> PromptBuilder.buildBugPrompt(fileName, code);
            case "optimize"   -> PromptBuilder.buildOptimizationPrompt(fileName, code);
            default           -> PromptBuilder.buildFullAnalysisPrompt(fileName, code);
        };

        // 3. Send to AI
        OutputFormatter.status("Sending to AI for " + mode + " analysis...");
        String response;
        try {
            response = aiService.chat(prompt);
        } catch (AIService.AIServiceException e) {
            OutputFormatter.error(e.getMessage());
            return CommandResult.handled();
        }

        // 4. Display the response
        OutputFormatter.aiResponse(response);

        // 5. Persist to database
        try {
            DatabaseManager.getInstance().saveAnalysis(fileName, filePath, mode, response);
        } catch (Exception e) {
            OutputFormatter.warn("Could not save analysis to history: " + e.getMessage());
        }

        return CommandResult.handled();
    }

    /**
     * Handles the free-form "ask" command — sends a question directly to the AI.
     */
    private CommandResult handleAsk(String question) {
        if (question.isEmpty()) {
            OutputFormatter.error("Missing question. Usage: ask \"<your question>\"");
            return CommandResult.handled();
        }

        // Strip surrounding quotes if present
        if ((question.startsWith("\"") && question.endsWith("\""))
            || (question.startsWith("'") && question.endsWith("'"))) {
            question = question.substring(1, question.length() - 1);
        }

        OutputFormatter.status("Thinking...");
        String prompt = PromptBuilder.buildAskPrompt(question);
        String response;
        try {
            response = aiService.chat(prompt);
        } catch (AIService.AIServiceException e) {
            OutputFormatter.error(e.getMessage());
            return CommandResult.handled();
        }

        OutputFormatter.aiResponse(response);
        return CommandResult.handled();
    }

    /**
     * Handles the 'history' command — fetches all past analyses from the database
     * and displays them in a formatted table.
     */
    private CommandResult handleHistory() {
        try {
            List<DatabaseManager.HistoryEntry> entries = DatabaseManager.getInstance().getHistory();
            if (entries.isEmpty()) {
                OutputFormatter.info("No analysis history found. Run an analysis command first.");
            } else {
                OutputFormatter.printHistory(entries);
            }
        } catch (Exception e) {
            OutputFormatter.error("Could not retrieve history: " + e.getMessage());
        }
        return CommandResult.handled();
    }

    private CommandResult handleUnknown(String command) {
        OutputFormatter.error("Unknown command: '" + command + "'. Type 'help' for available commands.");
        return CommandResult.handled();
    }

    // ── Command Result ─────────────────────────────────────────────────

    /**
     * Represents the outcome of processing a command.
     */
    public static class CommandResult {
        private final Type type;

        public enum Type { HANDLED, EXIT, EMPTY }

        private CommandResult(Type type) {
            this.type = type;
        }

        public static CommandResult handled() { return new CommandResult(Type.HANDLED); }
        public static CommandResult exit()     { return new CommandResult(Type.EXIT); }
        public static CommandResult empty()    { return new CommandResult(Type.EMPTY); }

        public boolean isExit() { return type == Type.EXIT; }
    }
}
