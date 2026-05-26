package com.smartcli;

/**
 * PromptBuilder — Constructs structured system+user prompts for each analysis mode.
 *
 * Each method returns a complete prompt string that includes instructions for the LLM
 * and the user's code. The prompts are designed to elicit precise, line-referenced,
 * concise analysis from the AI model.
 */
public class PromptBuilder {

    // ── Full Analysis ──────────────────────────────────────────────────

    /**
     * Builds a prompt for comprehensive code analysis — covering bugs,
     * code quality, structure, and potential improvements.
     *
     * @param fileName the name of the source file
     * @param code     the full source code content
     * @return formatted prompt string
     */
    public static String buildFullAnalysisPrompt(String fileName, String code) {
        return """
            You are an expert software engineer and code reviewer.
            Analyze the following source file and provide a comprehensive review covering:

            1. **BUGS**: Identify any bugs, logical errors, or runtime issues. Reference line numbers.
            2. **CODE QUALITY**: Comment on naming, readability, and adherence to best practices.
            3. **STRUCTURE**: Evaluate the overall design — modularity, separation of concerns.
            4. **COMPLEXITY**: State the Time and Space complexity of each method/function using Big-O notation.
            5. **SUGGESTIONS**: Provide actionable improvement recommendations.

            Be precise and concise. Use markdown formatting. Reference line numbers where possible.

            FILE: %s

            CODE:
            ```
            %s
            ```
            """.formatted(fileName, code);
    }

    // ── Complexity Analysis ────────────────────────────────────────────

    /**
     * Builds a prompt specifically for time/space complexity analysis.
     *
     * @param fileName the name of the source file
     * @param code     the full source code content
     * @return formatted prompt string
     */
    public static String buildComplexityPrompt(String fileName, String code) {
        return """
            You are an expert algorithm analyst.
            Analyze the following code and for EACH method/function:

            1. Identify the method name and its line number range.
            2. State its **Time Complexity** using Big-O notation (e.g., O(N), O(1), O(N log N)).
            3. State its **Space Complexity** using Big-O notation.
            4. Briefly explain WHY — what drives the complexity (loops, recursion, data structures).

            Present results in a clear table or structured list.
            Be precise. Reference line numbers.

            FILE: %s

            CODE:
            ```
            %s
            ```
            """.formatted(fileName, code);
    }

    // ── Bug Detection ──────────────────────────────────────────────────

    /**
     * Builds a prompt targeting bug detection and fix suggestions.
     *
     * @param fileName the name of the source file
     * @param code     the full source code content
     * @return formatted prompt string
     */
    public static String buildBugPrompt(String fileName, String code) {
        return """
            You are an expert software debugger.
            Carefully analyze the following code for:

            1. **Bugs**: Logical errors, off-by-one errors, null pointer risks, race conditions.
            2. **Edge Cases**: Inputs that could cause failures or unexpected behavior.
            3. **Security Issues**: Injection vulnerabilities, unsafe operations, resource leaks.

            For EACH issue found:
            - State the **line number(s)** affected.
            - Describe the **problem** clearly.
            - Provide a **suggested fix** with corrected code.

            If no bugs are found, say so explicitly.
            Be precise and concise. Use markdown formatting.

            FILE: %s

            CODE:
            ```
            %s
            ```
            """.formatted(fileName, code);
    }

    // ── Optimization ───────────────────────────────────────────────────

    /**
     * Builds a prompt for algorithmic and code-level optimization suggestions.
     *
     * @param fileName the name of the source file
     * @param code     the full source code content
     * @return formatted prompt string
     */
    public static String buildOptimizationPrompt(String fileName, String code) {
        return """
            You are an expert performance engineer.
            Analyze the following code and suggest optimizations at two levels:

            **ALGORITHMIC OPTIMIZATIONS:**
            - Can any algorithm be replaced with a more efficient one?
            - State the current vs. improved Big-O complexity.
            - Provide concrete alternative approaches.

            **CODE-LEVEL OPTIMIZATIONS:**
            - Unnecessary object allocations, redundant computations, inefficient data structures.
            - Language-specific best practices (e.g., StringBuilder vs. String concatenation in Java).

            For each suggestion:
            - Reference the **line number(s)** affected.
            - Explain the **before** (current) and **after** (optimized) approach.
            - Estimate the **performance impact**.

            Be precise and concise. Use markdown formatting.

            FILE: %s

            CODE:
            ```
            %s
            ```
            """.formatted(fileName, code);
    }

    // ── Free-form Question ─────────────────────────────────────────────

    /**
     * Builds a prompt for a free-form question with no file context.
     *
     * @param question the user's question
     * @return formatted prompt string
     */
    public static String buildAskPrompt(String question) {
        return """
            You are an expert software engineer and computer scientist.
            Answer the following question clearly, concisely, and accurately.
            Use code examples where helpful. Use markdown formatting.

            QUESTION: %s
            """.formatted(question);
    }
}
