package com.sc.model.client;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.sc.model.entity.ModelProvider;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * WebFlux-based HTTP client for calling AI model APIs.
 * All providers use OpenAI-compatible API format.
 * Supports streaming and non-streaming requests.
 */
@Slf4j
@Component
public class ModelClient {

    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * Call a chat completion endpoint (OpenAI-compatible).
     *
     * @param provider    the target provider
     * @param requestBody the raw request JSON body (messages, model, stream, etc.)
     * @return the raw response JSON string
     */
    public String chatCompletion(ModelProvider provider, String requestBody) {
        String url = buildUrl(provider, "/v1/chat/completions");
        Map<String, String> headers = buildHeaders(provider);

        log.debug("Calling chat completion: provider={}, url={}", provider.getName(), url);

        WebClient client = createWebClient();

        try {
            String response = client.post()
                    .uri(url)
                    .headers(h -> headers.forEach(h::add))
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue(requestBody)
                    .retrieve()
                    .bodyToMono(String.class)
                    .timeout(Duration.ofSeconds(120))
                    .block();

            log.debug("Chat completion response received from provider={}", provider.getName());
            return response;
        } catch (WebClientResponseException e) {
            log.error("Chat completion failed: provider={}, status={}, body={}",
                    provider.getName(), e.getStatusCode(), e.getResponseBodyAsString());
            throw new RuntimeException("Model API error: " + e.getStatusCode() + " - " + e.getResponseBodyAsString(), e);
        } catch (Exception e) {
            log.error("Chat completion failed: provider={}, error={}", provider.getName(), e.getMessage());
            throw new RuntimeException("Model API connection error: " + e.getMessage(), e);
        }
    }

    /**
     * Stream a chat completion response (SSE).
     *
     * @param provider    the target provider
     * @param requestBody the raw request JSON body
     * @return Flux of response chunks as strings
     */
    public reactor.core.publisher.Flux<String> chatCompletionStream(ModelProvider provider, String requestBody) {
        String url = buildUrl(provider, "/v1/chat/completions");
        Map<String, String> headers = buildHeaders(provider);

        log.debug("Calling streaming chat completion: provider={}, url={}", provider.getName(), url);

        WebClient client = createWebClient();

        return client.post()
                .uri(url)
                .headers(h -> headers.forEach(h::add))
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(requestBody)
                .accept(MediaType.TEXT_EVENT_STREAM)
                .retrieve()
                .bodyToFlux(String.class)
                .timeout(Duration.ofSeconds(300));
    }

    /**
     * List available models from a provider.
     *
     * @param provider the target provider
     * @return list of model IDs
     */
    public List<String> listModels(ModelProvider provider) {
        String url = buildUrl(provider, "/v1/models");
        Map<String, String> headers = buildHeaders(provider);

        log.debug("Listing models: provider={}, url={}", provider.getName(), url);

        WebClient client = createWebClient();

        try {
            String response = client.get()
                    .uri(url)
                    .headers(h -> headers.forEach(h::add))
                    .accept(MediaType.APPLICATION_JSON)
                    .retrieve()
                    .bodyToMono(String.class)
                    .timeout(Duration.ofSeconds(30))
                    .block();

            return parseModelIds(response);
        } catch (WebClientResponseException e) {
            log.error("List models failed: provider={}, status={}", provider.getName(), e.getStatusCode());
            return Collections.emptyList();
        } catch (Exception e) {
            log.error("List models failed: provider={}, error={}", provider.getName(), e.getMessage());
            return Collections.emptyList();
        }
    }

    // ---- Helper methods ----

    private String buildUrl(ModelProvider provider, String path) {
        String baseUrl = provider.getBaseUrl();
        if (baseUrl.endsWith("/")) {
            baseUrl = baseUrl.substring(0, baseUrl.length() - 1);
        }
        return baseUrl + path;
    }

    private Map<String, String> buildHeaders(ModelProvider provider) {
        Map<String, String> headers = new java.util.LinkedHashMap<>();
        headers.put("Content-Type", "application/json");

        String apiKey = provider.getApiKey();
        if (apiKey != null && !apiKey.isEmpty()) {
            headers.put("Authorization", "Bearer " + apiKey);
        }

        return headers;
    }

    private WebClient createWebClient() {
        return WebClient.builder()
                .codecs(configurer -> configurer.defaultCodecs().maxInMemorySize(16 * 1024 * 1024))
                .build();
    }

    /**
     * Parse model IDs from the /v1/models response.
     * Handles both OpenAI format: {"data": [{"id": "gpt-4o", ...}]} and simple arrays.
     */
    private List<String> parseModelIds(String responseBody) {
        List<String> modelIds = new ArrayList<>();
        try {
            JsonNode root = objectMapper.readTree(responseBody);

            // OpenAI format: {"data": [...]}
            if (root.has("data") && root.get("data").isArray()) {
                ArrayNode dataArray = (ArrayNode) root.get("data");
                for (JsonNode item : dataArray) {
                    if (item.has("id")) {
                        modelIds.add(item.get("id").asText());
                    }
                }
            }
            // Array of strings or objects at root level
            else if (root.isArray()) {
                for (JsonNode item : root) {
                    if (item.isTextual()) {
                        modelIds.add(item.asText());
                    } else if (item.has("id")) {
                        modelIds.add(item.get("id").asText());
                    }
                }
            }
        } catch (Exception e) {
            log.error("Failed to parse model list response: {}", e.getMessage());
        }
        return modelIds;
    }
}
