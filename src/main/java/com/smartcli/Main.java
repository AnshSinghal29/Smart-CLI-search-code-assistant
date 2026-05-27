package com.smartcli;

import java.util.Scanner;

/**
 * Main — Entry point for the SmartCLI AI Code Assistant.
 *
 * Initializes the AI service, prints the welcome banner, and runs the
 * interactive command loop (REPL) that reads from standard input.
 */
public class Main {

    public static void main(String[] args) {
        // Print the welcome banner
        OutputFormatter.printBanner();

        // Initialize the AI service
        AIService aiService;
        try {
            aiService = new AIService();
            OutputFormatter.success("AI service connected (model: " + aiService.getModelName() + ")");
        } catch (AIService.AIServiceException e) {
            OutputFormatter.error(e.getMessage());
            OutputFormatter.warn("You can still use 'help' and 'exit', but analysis commands will not work.");
            OutputFormatter.warn("Set your API key and restart SmartCLI.");
            aiService = null;
        }

        // Create and start the embedded Web Server
        WebServer webServer = new WebServer(aiService);
        webServer.start();

        // Create the command router
        CommandRouter router = new CommandRouter(aiService);

        // REPL loop
        Scanner scanner = new Scanner(System.in);
        while (true) {
            OutputFormatter.prompt();

            if (!scanner.hasNextLine()) {
                // EOF (e.g., piped input ended)
                break;
            }

            String input = scanner.nextLine().trim();

            // Skip empty lines
            if (input.isEmpty()) {
                continue;
            }

            // Guard: if AI service is unavailable, only allow help/exit
            if (aiService == null && isAnalysisCommand(input)) {
                OutputFormatter.error("AI service is not available. Set OPENAI_API_KEY and restart.");
                continue;
            }

            // Route the command
            CommandRouter.CommandResult result = router.route(input);

            if (result.isExit()) {
                break;
            }
        }

        scanner.close();
    }

    /**
     * Checks if the input is an analysis command (requires AI service).
     */
    private static boolean isAnalysisCommand(String input) {
        String command = input.split("\\s+", 2)[0].toLowerCase();
        return switch (command) {
            case "analyze", "complexity", "bugs", "optimize", "ask" -> true;
            default -> false;
        };
    }
}
