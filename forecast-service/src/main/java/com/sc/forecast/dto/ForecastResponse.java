package com.sc.forecast.dto;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * Forecast response DTO.
 * Contains the prediction results and quality metrics for a completed forecast.
 */
@Data
public class ForecastResponse {

    /** Forecast task ID */
    private Long taskId;

    /** Task name */
    private String name;

    /** Forecasting model type used */
    private String modelType;

    /** Task status */
    private String status;

    /** Prediction values: [{"period": "...", "value": ..., "lower": ..., "upper": ...}] */
    private List<Map<String, Object>> predictions;

    /** Forecast quality metrics: {"mae": ..., "rmse": ..., "mape": ...} */
    private Map<String, Object> metrics;

    /** When the result was generated */
    private LocalDateTime createdAt;
}
