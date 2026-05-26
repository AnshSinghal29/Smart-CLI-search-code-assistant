package com.smartcli;

import dev.langchain4j.model.chat.ChatLanguageModel;
import dev.langchain4j.model.openai.OpenAiChatModel;

/**
 * AIService — LangChain4j integration for communicating with an LLM provider.
 *
 * Initializes a ChatLanguageModel (OpenAI by default) and exposes a simple
 * {@code chat(prompt)} method. The API key is read from the OPENAI_API_KEY
 * environment variable — it is never hardcoded.
 */
public class AIService {

    /** The underlying LangChain4j chat model instance. */
    private final ChatLanguageModel model;

    /**
     * Creates a new AIService connected to the configured LLM provider.
     *
     * @throws AIServiceException if the API key is missing or the model fails to initialize
     */
    public AIService() throws AIServiceException {
        String apiKey = System.getenv("OPENAI_API_KEY");

        if (apiKey == null || apiKey.isBlank()) {
            throw new AIServiceException(
                "OPENAI_API_KEY environment variable is not set.\n" +
                "  Set it with:  $env:OPENAI_API_KEY=\"sk-...\"  (PowerShell)\n" +
                "           or:  set OPENAI_API_KEY=sk-...       (CMD)"
            );
        }

        try {
            this.model = OpenAiChatModel.builder()
                .apiKey(apiKey)
                .modelName("gpt-4o-mini")
                .temperature(0.3)        // Lower temperature for precise analysis
                .maxTokens(2048)
                .build();
        } catch (Exception e) {
            throw new AIServiceException("Failed to initialize AI model: " + e.getMessage());
        }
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
