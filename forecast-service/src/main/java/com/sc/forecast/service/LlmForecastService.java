package com.sc.forecast.service;

import java.util.List;
import java.util.Map;

/**
 * Service for LLM-based forecasting.
 * Uses an AI language model to analyze historical data and generate predictions.
 */
public interface LlmForecastService {

    /**
     * Generate forecast predictions using an LLM.
     * Prepares historical data as context, calls the model service,
     * and parses/validates the results.
     *
     * @param historicalData list of {"period": "...", "value": ...} data points
     * @param horizon        number of future periods to predict
     * @param parameters     additional parameters (model name, confidence level, etc.)
     * @return list of predicted {"period": "...", "value": ...} data points
     */
    List<Map<String, Object>> generateForecast(
            List<Map<String, Object>> historicalData,
            int horizon,
            Map<String, Object> parameters
    );

    /**
     * Build the system prompt that instructs the LLM how to perform forecasting.
     *
     * @return the system prompt string
     */
    String buildSystemPrompt();

    /**
     * Build the user message containing historical data and forecast request.
     *
     * @param historicalData the historical data points
     * @param horizon        number of periods to forecast
     * @param parameters     additional parameters
     * @return the user message string
     */
    String buildUserMessage(
            List<Map<String, Object>> historicalData,
            int horizon,
            Map<String, Object> parameters
    );

    /**
     * Parse the LLM response into structured forecast results.
     *
     * @param llmResponse the raw LLM response text
     * @return list of {"period": "...", "value": ...} data points
     */
    List<Map<String, Object>> parseLlmResponse(String llmResponse);
}
