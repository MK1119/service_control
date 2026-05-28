package com.sc.forecast.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.sc.forecast.dto.ForecastRequest;
import com.sc.forecast.dto.ForecastResponse;
import com.sc.forecast.entity.ForecastTask;

import java.util.List;

/**
 * Service for managing and executing forecast tasks.
 */
public interface ForecastService extends IService<ForecastTask> {

    /**
     * Create a new forecast task.
     *
     * @param request the forecast request with configuration
     * @return the created task
     */
    ForecastTask createTask(ForecastRequest request);

    /**
     * Execute a forecast task by ID.
     * This method loads the task, gathers historical data, runs the chosen
     * forecasting method, and stores the results.
     *
     * @param taskId the task ID to execute
     * @return the forecast response with predictions and metrics
     */
    ForecastResponse executeTask(Long taskId);

    /**
     * Get the latest result for a given task.
     *
     * @param taskId the task ID
     * @return the forecast response, or null if no result exists
     */
    ForecastResponse getResult(Long taskId);

    /**
     * List all tasks for a tenant.
     *
     * @param tenantId the tenant ID
     * @return list of forecast tasks
     */
    List<ForecastTask> listTasks(Long tenantId);

    /**
     * Run linear regression forecasting on historical data.
     *
     * @param historicalData array of historical values
     * @param horizon        number of periods to forecast
     * @return predicted values
     */
    double[] linearRegression(double[] historicalData, int horizon);

    /**
     * Run simple moving average forecasting (ARIMA-like baseline).
     *
     * @param historicalData array of historical values
     * @param horizon        number of periods to forecast
     * @param windowSize     moving average window size
     * @return predicted values
     */
    double[] movingAverage(double[] historicalData, int horizon, int windowSize);

    /**
     * Compute forecast accuracy metrics.
     *
     * @param actual      actual values
     * @param predicted   predicted values (same length as actual)
     * @return map of metric name to value (mae, rmse, mape)
     */
    java.util.Map<String, Object> computeMetrics(double[] actual, double[] predicted);
}
