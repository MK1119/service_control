package com.sc.forecast.dto;

import lombok.Data;

import java.util.List;
import java.util.Map;

/**
 * Forecast request DTO.
 * Contains the input data and configuration for a forecast operation.
 */
@Data
public class ForecastRequest {

    /** Tenant ID */
    private Long tenantId;

    /** Task name */
    private String name;

    /** Task type: SALES, DEMAND, INVENTORY, TREND */
    private String taskType;

    /** Forecasting model type: LINEAR, ARIMA, PROPHET, LLM */
    private String modelType;

    /** Number of future periods to predict */
    private Integer horizon;

    /** Historical data points as [timestamp, value] pairs */
    private List<Map<String, Object>> historicalData;

    /** Additional configuration parameters */
    private Map<String, Object> parameters;

    /** Data source ID (alternative to providing historicalData directly) */
    private Long dataSourceId;
}
