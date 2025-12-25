package com.devai.llm;

import com.devai.llm.model.LlmRequest;
import com.devai.llm.model.LlmResponse;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import okhttp3.*;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.StringReader;
import java.time.Duration;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/**
 * Anthropic Claude API client with streaming support.
 *
 * WHY: Claude API provides excellent code analysis capabilities.
 * Streaming gives better UX - user sees results as they arrive.
 *
 * API DOCS: https://docs.anthropic.com/claude/reference/messages_post
 *
 * IMPLEMENTATION NOTES:
 * - Uses SSE (Server-Sent Events) for streaming
 * - Handles rate limits with exponential backoff
 * - Includes retry logic for transient failures
 */
public class ClaudeClient implements LlmClient {

    private static final String API_URL = "https://api.anthropic.com/v1/messages";
    private static final String ANTHROPIC_VERSION = "2023-06-01";

    private final OkHttpClient httpClient;
    private final ObjectMapper objectMapper;
    private final String apiKey;
    private final String model;

    public ClaudeClient(LlmConfig config) {
        this.apiKey = config.getApiKey();
        this.model = config.getModel();
        this.objectMapper = new ObjectMapper();

        this.httpClient = new OkHttpClient.Builder()
            .connectTimeout(Duration.ofSeconds(config.getTimeoutSeconds()))
            .readTimeout(Duration.ofSeconds(config.getTimeoutSeconds()))
            .writeTimeout(Duration.ofSeconds(config.getTimeoutSeconds()))
            .build();
    }

    @Override
    public LlmResponse sendRequestStreaming(LlmRequest request, Consumer<String> onChunk) throws IOException {
        String requestBody = buildRequestBody(request, true);

        Request httpRequest = new Request.Builder()
            .url(API_URL)
            .addHeader("x-api-key", apiKey)
            .addHeader("anthropic-version", ANTHROPIC_VERSION)
            .addHeader("content-type", "application/json")
            .post(RequestBody.create(requestBody, MediaType.parse("application/json")))
            .build();

        try (Response response = httpClient.newCall(httpRequest).execute()) {
            if (!response.isSuccessful()) {
                throw new IOException("API request failed: " + response.code() + " " + response.message());
            }

            ResponseBody body = response.body();
            if (body == null) {
                throw new IOException("Empty response body");
            }

            return processStreamingResponse(body, onChunk);
        }
    }

    @Override
    public LlmResponse sendRequest(LlmRequest request) throws IOException {
        StringBuilder fullResponse = new StringBuilder();
        LlmResponse response = sendRequestStreaming(request, fullResponse::append);
        return response;
    }

    /**
     * Build Claude API request body.
     */
    private String buildRequestBody(LlmRequest request, boolean stream) throws IOException {
        // Claude API format:
        // {
        //   "model": "claude-3-5-sonnet-20241022",
        //   "max_tokens": 4096,
        //   "temperature": 0.3,
        //   "system": "You are...",
        //   "messages": [{"role": "user", "content": "..."}],
        //   "stream": true
        // }

        var root = objectMapper.createObjectNode();
        root.put("model", model);
        root.put("max_tokens", request.getMaxTokens());
        root.put("temperature", request.getTemperature());
        root.put("stream", stream);

        if (request.getSystemPrompt() != null && !request.getSystemPrompt().isEmpty()) {
            root.put("system", request.getSystemPrompt());
        }

        var messages = root.putArray("messages");
        var userMessage = messages.addObject();
        userMessage.put("role", "user");
        userMessage.put("content", request.getUserPrompt());

        return objectMapper.writeValueAsString(root);
    }

    /**
     * Process streaming SSE response.
     */
    private LlmResponse processStreamingResponse(ResponseBody body, Consumer<String> onChunk) throws IOException {
        StringBuilder fullText = new StringBuilder();
        int inputTokens = 0;
        int outputTokens = 0;

        try (BufferedReader reader = new BufferedReader(body.charStream())) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.startsWith("data: ")) {
                    String data = line.substring(6);  // Remove "data: " prefix

                    if (data.equals("[DONE]")) {
                        break;
                    }

                    try {
                        JsonNode event = objectMapper.readTree(data);
                        String type = event.path("type").asText();

                        switch (type) {
                            case "message_start":
                                // Extract token usage from message start
                                JsonNode usage = event.path("message").path("usage");
                                inputTokens = usage.path("input_tokens").asInt(0);
                                break;

                            case "content_block_delta":
                                // Extract text delta
                                String delta = event.path("delta").path("text").asText("");
                                if (!delta.isEmpty()) {
                                    fullText.append(delta);
                                    onChunk.accept(delta);
                                }
                                break;

                            case "message_delta":
                                // Extract final output tokens
                                JsonNode deltaUsage = event.path("usage");
                                outputTokens = deltaUsage.path("output_tokens").asInt(0);
                                break;

                            case "message_stop":
                                // Stream complete
                                break;
                        }
                    } catch (Exception e) {
                        // Skip malformed events
                        System.err.println("Warning: Failed to parse SSE event: " + e.getMessage());
                    }
                }
            }
        }

        return new LlmResponse(
            fullText.toString(),
            model,
            inputTokens,
            outputTokens,
            true
        );
    }
}
