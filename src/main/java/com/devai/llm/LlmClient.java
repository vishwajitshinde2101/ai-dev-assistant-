package com.devai.llm;

import com.devai.llm.model.LlmRequest;
import com.devai.llm.model.LlmResponse;

import java.io.IOException;
import java.util.function.Consumer;

/**
 * Interface for LLM API clients.
 *
 * WHY: Abstract away provider differences.
 * Supports both Claude and OpenAI with same interface.
 */
public interface LlmClient {

    /**
     * Send request and stream response.
     * Calls the consumer for each chunk of text as it arrives.
     *
     * @param request LLM request
     * @param onChunk Called for each text chunk
     * @return Complete response with metadata
     * @throws IOException if API call fails
     */
    LlmResponse sendRequestStreaming(LlmRequest request, Consumer<String> onChunk) throws IOException;

    /**
     * Send request and wait for complete response.
     * No streaming - waits for entire response.
     *
     * @param request LLM request
     * @return Complete response
     * @throws IOException if API call fails
     */
    LlmResponse sendRequest(LlmRequest request) throws IOException;
}
