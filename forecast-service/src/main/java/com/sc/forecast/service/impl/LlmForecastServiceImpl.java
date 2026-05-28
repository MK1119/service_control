package com.sc.forecast.service.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sc.forecast.service.LlmForecastService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import java.time.Duration;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Implementation of LlmForecastService.
 * Uses an AI language model to analyze historical data and generate predictions.
 * Calls the model service via OpenAI-compatible chat completion API.
 */
@Slf4j
@Service
public class LlmForecastServiceImpl implements LlmForecastService {

    @Value("${forecast.model-service-url:http://localhost:8082}")
    private String modelServiceUrl;

    @Value("${forecast.max-data-points:500}")
    private int maxDataPoints;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public List<Map<String, Object>> generateForecast(
            List<Map<String, Object>> historicalData,
            int horizon,
            Map<String, Object> parameters) {

        log.info("Generating LLM forecast: dataPoints={}, horizon={}", historicalData.size(), horizon);

        // Limit data points to avoid exceeding token limits
        List<Map<String, Object>> dataToSend = historicalData;
        if (historicalData.size() > maxDataPoints) {
            dataToSend = historicalData.subList(
                    historicalData.size() - maxDataPoints, historicalData.size());
            log.info("Trimmed data from {} to {} points", historicalData.size(), maxDataPoints);
        }

        String systemPrompt = buildSystemPrompt();
        String userMessage = buildUserMessage(dataToSend, horizon, parameters);

        String requestBody = buildRequestBody(systemPrompt, userMessage, parameters);

        try {
            String llmResponse = callModelService(requestBody);
            List<Map<String, Object>> results = parseLlmResponse(llmResponse);

            if (results.isEmpty()) {
                log.warn("LLM returned empty results, falling back to linear regression");
                return fallbackForecast(dataToSend, horizon);
            }

            log.info("LLM forecast completed: {} predictions generated", results.size());
            return results;

        } catch (Exception e) {
            log.error("LLM forecast failed: {}, falling back to linear regression", e.getMessage());
            return fallbackForecast(dataToSend, horizon);
        }
    }

    @Override
    public String buildSystemPrompt() {
        return "You are an expert data analyst and forecaster. Your task is to analyze " +
                "historical time series data and generate accurate predictions for future periods.\n\n" +
                "INSTRUCTIONS:\n" +
                "1. Analyze the historical data for trends, seasonality, and patterns.\n" +
                "2. Generate predictions for the specified number of future periods.\n" +
                "3. Consider growth trends, seasonal variations, and cyclical patterns.\n" +
                "4. Return your response as a valid JSON array.\n\n" +
                "OUTPUT FORMAT:\n" +
                "Return a JSON array of objects, each with:\n" +
                "- \"period\": the period label (e.g., \"2025-01\")\n" +
                "- \"value\": the predicted numeric value\n\n" +
                "Example response:\n" +
                "[{\"period\": \"2025-01\", \"value\": 123.45}, {\"period\": \"2025-02\", \"value\": 130.12}]\n\n" +
                "IMPORTANT: Return ONLY the JSON array, no additional text or explanation.";
    }

    @Override
    public String buildUserMessage(
            List<Map<String, Object>> historicalData,
            int horizon,
            Map<String, Object> parameters) {

        StringBuilder sb = new StringBuilder();
        sb.append("Please forecast the next ").append(horizon).append(" periods based on the following historical data:\n\n");

        // Format data as a table
        sb.append("Period | Value\n");
        sb.append("-------|------\n");
        for (Map<String, Object> point : historicalData) {
            sb.append(point.get("period")).append(" | ").append(point.get("value")).append("\n");
        }

        // Add context if parameters contain description
        if (parameters != null && parameters.containsKey("description")) {
            sb.append("\nContext: ").append(parameters.get("description")).append("\n");
        }

        sb.append("\nForecast the next ").append(horizon).append(" periods. Return as JSON array.");
        return sb.toString();
    }

    @Override
    public List<Map<String, Object>> parseLlmResponse(String llmResponse) {
        List<Map<String, Object>> results = new ArrayList<>();

        try {
            // Try to extract JSON array from the response
            String jsonStr = extractJsonArray(llmResponse);
            if (jsonStr != null) {
                results = objectMapper.readValue(jsonStr, new TypeReference<List<Map<String, Object>>>() {});
            }
        } catch (Exception e) {
            log.error("Failed to parse LLM response: {}", e.getMessage());

            // Try alternative parsing: extract individual objects
            try {
                results = parseAlternativeFormat(llmResponse);
            } catch (Exception e2) {
                log.error("Alternative parsing also failed: {}", e2.getMessage());
            }
        }

        // Validate results
        return validateResults(results);
    }

    // ---- Private helper methods ----

    private String buildRequestBody(String systemPrompt, String userMessage, Map<String, Object> parameters) {
        try {
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("model", getModelName(parameters));
            body.put("temperature", 0.3);
            body.put("max_tokens", 2000);

            List<Map<String, String>> messages = new ArrayList<>();
            Map<String, String> systemMsg = new LinkedHashMap<>();
            systemMsg.put("role", "system");
            systemMsg.put("content", systemPrompt);
            messages.add(systemMsg);

            Map<String, String> userMsg = new LinkedHashMap<>();
            userMsg.put("role", "user");
            userMsg.put("content", userMessage);
            messages.add(userMsg);

            body.put("messages", messages);

            return objectMapper.writeValueAsString(body);
        } catch (Exception e) {
            throw new RuntimeException("Failed to build request body", e);
        }
    }

    private String getModelName(Map<String, Object> parameters) {
        if (parameters != null && parameters.containsKey("modelName")) {
            return String.valueOf(parameters.get("modelName"));
        }
        return "deepseek-chat";
    }

    private String callModelService(String requestBody) {
        String url = modelServiceUrl + "/v1/chat/completions";

        WebClient client = WebClient.builder()
                .codecs(configurer -> configurer.defaultCodecs().maxInMemorySize(16 * 1024 * 1024))
                .build();

        try {
            String response = client.post()
                    .uri(url)
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue(requestBody)
                    .retrieve()
                    .bodyToMono(String.class)
                    .timeout(Duration.ofSeconds(120))
                    .block();

            // Extract the content from the chat completion response
            JsonNode root = objectMapper.readTree(response);
            JsonNode choices = root.get("choices");
            if (choices != null && choices.isArray() && !choices.isEmpty()) {
                JsonNode message = choices.get(0).get("message");
                if (message != null && message.has("content")) {
                    return message.get("content").asText();
                }
            }

            return response;

        } catch (WebClientResponseException e) {
            log.error("Model service call failed: status={}, body={}", e.getStatusCode(), e.getResponseBodyAsString());
            throw new RuntimeException("Model service error: " + e.getMessage(), e);
        } catch (Exception e) {
            log.error("Model service call failed: {}", e.getMessage());
            throw new RuntimeException("Model service connection error: " + e.getMessage(), e);
        }
    }

    /**
     * Extract a JSON array from LLM response text.
     * Handles responses with markdown code blocks or surrounding text.
     */
    private String extractJsonArray(String text) {
        if (text == null) return null;

        // Try to find JSON array in markdown code block
        Pattern codeBlockPattern = Pattern.compile("```(?:json)?\\s*\\n?(\\[.*?\\])\\s*\\n?```", Pattern.DOTALL);
        Matcher matcher = codeBlockPattern.matcher(text);
        if (matcher.find()) {
            return matcher.group(1);
        }

        // Try to find raw JSON array
        Pattern jsonArrayPattern = Pattern.compile("\\[\\s*\\{.*?\\}\\s*\\]", Pattern.DOTALL);
        matcher = jsonArrayPattern.matcher(text);
        if (matcher.find()) {
            return matcher.group(0);
        }

        return null;
    }

    /**
     * Try to parse alternative formats from LLM response.
     */
    private List<Map<String, Object>> parseAlternativeFormat(String text) {
        List<Map<String, Object>> results = new ArrayList<>();

        // Try to extract individual objects
        Pattern objectPattern = Pattern.compile("\\{[^{}]*\"period\"[^{}]*\"value\"[^{}]*\\}", Pattern.DOTALL);
        Matcher matcher = objectPattern.matcher(text);

        while (matcher.find()) {
            try {
                Map<String, Object> obj = objectMapper.readValue(matcher.group(0),
                        new TypeReference<Map<String, Object>>() {});
                results.add(obj);
            } catch (Exception e) {
                // Skip invalid objects
            }
        }

        return results;
    }

    /**
     * Validate and clean forecast results.
     */
    private List<Map<String, Object>> validateResults(List<Map<String, Object>> results) {
        List<Map<String, Object>> validated = new ArrayList<>();

        for (Map<String, Object> point : results) {
            if (point.containsKey("period") && point.containsKey("value")) {
                Map<String, Object> clean = new LinkedHashMap<>();
                clean.put("period", point.get("period"));

                // Ensure value is numeric
                Object value = point.get("value");
                if (value instanceof Number) {
                    clean.put("value", ((Number) value).doubleValue());
                } else {
                    try {
                        clean.put("value", Double.parseDouble(String.valueOf(value)));
                    } catch (NumberFormatException e) {
                        continue; // Skip invalid values
                    }
                }

                validated.add(clean);
            }
        }

        return validated;
    }

    /**
     * Fallback forecast using simple linear regression when LLM fails.
     */
    private List<Map<String, Object>> fallbackForecast(List<Map<String, Object>> historicalData, int horizon) {
        double[] values = historicalData.stream()
                .mapToDouble(p -> p.get("value") instanceof Number ? ((Number) p.get("value")).doubleValue() : 0.0)
                .toArray();

        // Simple linear regression
        org.apache.commons.math3.stat.regression.SimpleRegression regression =
                new org.apache.commons.math3.stat.regression.SimpleRegression();
        for (int i = 0; i < values.length; i++) {
            regression.addData(i, values[i]);
        }

        List<Map<String, Object>> results = new ArrayList<>();
        java.time.format.DateTimeFormatter formatter = java.time.format.DateTimeFormatter.ofPattern("yyyy-MM");
        String lastPeriod = historicalData.isEmpty() ? "2025-01" :
                String.valueOf(historicalData.get(historicalData.size() - 1).get("period"));

        for (int i = 0; i < horizon; i++) {
            Map<String, Object> point = new LinkedHashMap<>();
            try {
                java.time.LocalDateTime periodDate = java.time.LocalDateTime.parse(lastPeriod + "-01",
                        java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd"));
                periodDate = periodDate.plusMonths(i + 1);
                point.put("period", periodDate.format(formatter));
            } catch (Exception e) {
                point.put("period", "T+" + (i + 1));
            }
            point.put("value", Math.round(regression.predict(values.length + i) * 100.0) / 100.0);
            results.add(point);
        }

        return results;
    }
}
