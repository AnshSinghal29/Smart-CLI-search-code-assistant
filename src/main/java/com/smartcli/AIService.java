package com.smartcli;

import dev.langchain4j.model.chat.ChatLanguageModel;
import dev.langchain4j.model.googleai.GoogleAiGeminiChatModel;

/**
 * AIService — LangChain4j integration for communicating with an LLM provider.
 *
 * Initializes a ChatLanguageModel (Google Gemini) and exposes a simple
 * {@code chat(prompt)} method. The API key is read from the GEMINI_API_KEY
 * environment variable — it is never hardcoded.
 */
public class AIService {

    /** The underlying LangChain4j chat model instance. */
    private final ChatLanguageModel model;

    /** The name of the model being used. */
    private final String modelName;

    /**
     * Creates a new AIService connected to Google Gemini.
     *
     * @throws AIServiceException if the API key is missing or the model fails to initialize
     */
    public AIService() throws AIServiceException {
        String apiKey = System.getenv("GEMINI_API_KEY");

        if (apiKey == null || apiKey.isBlank()) {
            throw new AIServiceException(
                "GEMINI_API_KEY environment variable is not set.\n" +
                "  Get a free key at: https://aistudio.google.com/apikey\n" +
                "  Set it with:  $env:GEMINI_API_KEY=\"your-key\"  (PowerShell)\n" +
                "           or:  set GEMINI_API_KEY=your-key       (CMD)"
            );
        }

        String resolvedModel = System.getenv("GEMINI_MODEL");
        if (resolvedModel == null || resolvedModel.isBlank()) {
            resolvedModel = "gemini-2.0-flash";
        }
        this.modelName = resolvedModel;

        try {
            this.model = GoogleAiGeminiChatModel.builder()
                .apiKey(apiKey)
                .modelName(resolvedModel)
                .temperature(0.3)        // Lower temperature for precise analysis
                .maxOutputTokens(2048)
                .build();
        } catch (Exception e) {
            throw new AIServiceException("Failed to initialize AI model: " + e.getMessage());
        }
    }

    /**
     * Returns the name of the model being used.
     *
     * @return the model name
     */
    public String getModelName() {
        return modelName;
    }

    /**
     * Sends a prompt to the LLM and returns the response.
     *
     * @param prompt the complete prompt string
     * @return the AI model's response text
     * @throws AIServiceException if the API call fails
     */
    public String chat(String prompt) throws AIServiceException {
        try {
            return model.generate(prompt);
        } catch (Exception e) {
            throw new AIServiceException("AI request failed: " + e.getMessage());
        }
    }

    // ── Custom Exception ───────────────────────────────────────────────

    /**
     * Exception thrown when the AI service encounters an error.
     */
    public static class AIServiceException extends Exception {
        public AIServiceException(String message) {
            super(message);
        }
    }
}

