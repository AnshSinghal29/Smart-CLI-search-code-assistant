package com.smartcli;

/**
 * OutputFormatter — ANSI-colored terminal output utilities.
 *
 * Provides helper methods to print styled, colored text to the console.
 * Detects if the terminal likely supports ANSI escape codes and falls back
 * to plain text on unsupported terminals (e.g., Windows CMD without ANSI).
 */
public class OutputFormatter {

    // ── ANSI Escape Codes ──────────────────────────────────────────────
    private static final String RESET   = "\u001B[0m";
    private static final String BOLD    = "\u001B[1m";
    private static final String DIM     = "\u001B[2m";
    private static final String RED     = "\u001B[31m";
    private static final String GREEN   = "\u001B[32m";
    private static final String YELLOW  = "\u001B[33m";
    private static final String BLUE    = "\u001B[34m";
    private static final String MAGENTA = "\u001B[35m";
    private static final String CYAN    = "\u001B[36m";
    private static final String WHITE   = "\u001B[37m";

    /** Whether the current terminal supports ANSI escape sequences. */
    private static final boolean ANSI_SUPPORTED = detectAnsiSupport();

    // ── Public API ─────────────────────────────────────────────────────

    /** Print a success message in green. */
    public static void success(String message) {
        System.out.println(colorize(GREEN + BOLD, "  ✔ ") + colorize(GREEN, message));
    }

    /** Print an error message in red. */
    public static void error(String message) {
        System.out.println(colorize(RED + BOLD, "  ✖ ") + colorize(RED, message));
    }

    /** Print a warning / suggestion in yellow. */
    public static void warn(String message) {
        System.out.println(colorize(YELLOW, "  ⚠ " + message));
    }

    /** Print an informational message in cyan. */
    public static void info(String message) {
        System.out.println(colorize(CYAN, "  ℹ " + message));
    }

    /** Print a status / progress message in dim white. */
    public static void status(String message) {
        System.out.println(colorize(DIM, "  ⏳ " + message));
    }

    /** Print the CLI prompt character. */
    public static void prompt() {
        System.out.print(colorize(MAGENTA + BOLD, "\n  ❯ "));
    }

    /** Print a section divider line. */
    public static void divider() {
        System.out.println(colorize(DIM, "  " + "─".repeat(60)));
    }

    /** Print a section header (bold + cyan). */
    public static void header(String title) {
        System.out.println();
        divider();
        System.out.println(colorize(CYAN + BOLD, "  " + title));
        divider();
    }

    /** Print the AI response body in cyan. */
    public static void aiResponse(String response) {
        header("AI RESPONSE");
        // Indent every line of the AI response for readability
        String[] lines = response.split("\n");
        for (String line : lines) {
            System.out.println(colorize(WHITE, "  " + line));
        }
        divider();
        System.out.println();
    }

    /** Print the welcome banner. */
    public static void printBanner() {
        System.out.println();
        System.out.println(colorize(CYAN + BOLD,    "  ╔══════════════════════════════════════════════════╗"));
        System.out.println(colorize(CYAN + BOLD,    "  ║                                                  ║"));
        System.out.println(colorize(MAGENTA + BOLD, "  ║       ✦  SmartCLI — AI Code Assistant  ✦         ║"));
        System.out.println(colorize(CYAN + BOLD,    "  ║                                                  ║"));
        System.out.println(colorize(CYAN + BOLD,    "  ╚══════════════════════════════════════════════════╝"));
        System.out.println(colorize(DIM,            "        Analyze · Debug · Optimize — from your terminal"));
        System.out.println();
        System.out.println(colorize(YELLOW,         "  Type 'help' for available commands."));
        System.out.println();
    }

    /** Print the help menu listing all available commands. */
    public static void printHelp() {
        System.out.println();
        System.out.println(colorize(CYAN + BOLD, "  AVAILABLE COMMANDS"));
        divider();
        System.out.printf("  %s  %-28s %s%n", colorize(GREEN, "analyze"),    colorize(DIM, "<file>"),          "Full AI analysis: bugs, style, structure");
        System.out.printf("  %s  %-28s %s%n", colorize(GREEN, "complexity"), colorize(DIM, "<file>"),          "Time & space complexity breakdown");
        System.out.printf("  %s  %-28s %s%n", colorize(GREEN, "bugs"),       colorize(DIM, "<file>"),          "Targeted bug detection & fix suggestions");
        System.out.printf("  %s  %-28s %s%n", colorize(GREEN, "optimize"),   colorize(DIM, "<file>"),          "Algorithmic & code-level optimizations");
        System.out.printf("  %s  %-28s %s%n", colorize(GREEN, "ask"),        colorize(DIM, "\"<question>\""),  "Free-form AI Q&A (no file needed)");
        System.out.printf("  %s  %-28s %s%n", colorize(GREEN, "help"),       "",                               "Show this help menu");
        System.out.printf("  %s  %-28s %s%n", colorize(GREEN, "exit"),       "",                               "Exit SmartCLI");
        divider();
        System.out.println();
    }

    /** Print a farewell message when the user exits. */
    public static void printGoodbye() {
        System.out.println();
        System.out.println(colorize(MAGENTA + BOLD, "  ✦ Goodbye! Happy coding. ✦"));
        System.out.println();
    }

    // ── Internal Helpers ───────────────────────────────────────────────

    /**
     * Wraps text with an ANSI color code (if supported), followed by a reset.
     */
    private static String colorize(String ansiCode, String text) {
        if (!ANSI_SUPPORTED) {
            return text;
        }
        return ansiCode + text + RESET;
    }

    /**
     * Best-effort detection of ANSI support.
     * Returns true if we're likely running inside a modern terminal emulator.
     */
    private static boolean detectAnsiSupport() {
        // If System.console() is null we're probably piped — still try ANSI
        String term = System.getenv("TERM");
        if (term != null && !term.equalsIgnoreCase("dumb")) {
            return true;
        }
        // Windows Terminal and modern PowerShell set WT_SESSION or ANSICON
        if (System.getenv("WT_SESSION") != null || System.getenv("ANSICON") != null) {
            return true;
        }
        // IntelliJ / VS Code integrated terminals
        if (System.getenv("TERMINAL_EMULATOR") != null) {
            return true;
        }
        // Default: assume support on non-Windows, or if console is present
        String os = System.getProperty("os.name", "").toLowerCase();
        return !os.contains("win") || System.console() != null;
    }
}
