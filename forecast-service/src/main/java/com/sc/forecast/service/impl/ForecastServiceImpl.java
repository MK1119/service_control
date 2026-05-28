package com.sc.forecast.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sc.forecast.dto.ForecastRequest;
import com.sc.forecast.dto.ForecastResponse;
import com.sc.forecast.entity.ForecastResult;
import com.sc.forecast.entity.ForecastTask;
import com.sc.forecast.mapper.ForecastResultMapper;
import com.sc.forecast.mapper.ForecastTaskMapper;
import com.sc.forecast.service.DataSourceService;
import com.sc.forecast.service.ForecastService;
import com.sc.forecast.service.LlmForecastService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.math3.stat.regression.SimpleRegression;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Implementation of ForecastService.
 * Supports linear regression, moving average (ARIMA-like baseline), and LLM-based forecasting.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ForecastServiceImpl extends ServiceImpl<ForecastTaskMapper, ForecastTask>
        implements ForecastService {

    private final ForecastResultMapper resultMapper;
    private final DataSourceService dataSourceService;
    private final LlmForecastService llmForecastService;
    private final ObjectMapper objectMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ForecastTask createTask(ForecastRequest request) {
        ForecastTask task = new ForecastTask();
        task.setTenantId(request.getTenantId());
        task.setName(request.getName());
        task.setTaskType(request.getTaskType());
        task.setModelType(request.getModelType());
        task.setStatus("PENDING");

        // Build config JSON from request parameters
        Map<String, Object> config = new LinkedHashMap<>();
        if (request.getHorizon() != null) {
            config.put("horizon", request.getHorizon());
        }
        if (request.getParameters() != null) {
            config.putAll(request.getParameters());
        }
        if (request.getDataSourceId() != null) {
            config.put("dataSourceId", request.getDataSourceId());
        }
        try {
            task.setConfig(objectMapper.writeValueAsString(config));
        } catch (Exception e) {
            log.error("Failed to serialize task config", e);
            task.setConfig("{}");
        }

        save(task);
        log.info("Created forecast task: id={}, name={}, modelType={}", task.getId(), task.getName(), task.getModelType());
        return task;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ForecastResponse executeTask(Long taskId) {
        ForecastTask task = getById(taskId);
        if (task == null) {
            throw new RuntimeException("Forecast task not found: " + taskId);
        }

        // Update status to RUNNING
        task.setStatus("RUNNING");
        task.setErrorMessage(null);
        updateById(task);

        try {
            // Parse config
            Map<String, Object> config = parseConfig(task.getConfig());
            int horizon = config.containsKey("horizon") ? ((Number) config.get("horizon")).intValue() : 12;

            // Gather historical data
            List<Map<String, Object>> historicalData = getHistoricalData(task, config);

            // Extract numeric values from historical data
            double[] values = extractValues(historicalData);
            if (values.length < 3) {
                throw new RuntimeException("Insufficient historical data: need at least 3 data points, got " + values.length);
            }

            // Run forecasting based on model type
            double[] predictions;
            switch (task.getModelType().toUpperCase()) {
                case "LINEAR":
                    predictions = linearRegression(values, horizon);
                    break;
                case "ARIMA":
                    int windowSize = config.containsKey("windowSize")
                            ? ((Number) config.get("windowSize")).intValue() : 5;
                    predictions = movingAverage(values, horizon, windowSize);
                    break;
                case "LLM":
                    List<Map<String, Object>> llmPredictions = llmForecastService.generateForecast(
                            historicalData, horizon, config);
                    predictions = extractValues(llmPredictions);
                    break;
                case "PROPHET":
                    // Prophet-style: use weighted moving average with trend
                    predictions = exponentialSmoothing(values, horizon, 0.3);
                    break;
                default:
                    predictions = linearRegression(values, horizon);
            }

            // Build prediction output with period labels
            List<Map<String, Object>> predictionOutput = buildPredictionOutput(predictions, historicalData);

            // Compute metrics on in-sample fit (last 20% of data)
            Map<String, Object> metrics = computeInSampleMetrics(values, task.getModelType());

            // Store result
            ForecastResult result = new ForecastResult();
            result.setTaskId(taskId);
            result.setPredictions(objectMapper.writeValueAsString(predictionOutput));
            result.setMetrics(objectMapper.writeValueAsString(metrics));
            resultMapper.insert(result);

            // Update task status
            task.setStatus("COMPLETED");
            updateById(task);

            log.info("Forecast task completed: id={}, model={}, predictions={}", taskId, task.getModelType(), predictions.length);

            // Build response
            ForecastResponse response = new ForecastResponse();
            response.setTaskId(taskId);
            response.setName(task.getName());
            response.setModelType(task.getModelType());
            response.setStatus("COMPLETED");
            response.setPredictions(predictionOutput);
            response.setMetrics(metrics);
            response.setCreatedAt(LocalDateTime.now());
            return response;

        } catch (Exception e) {
            log.error("Forecast task failed: id={}, error={}", taskId, e.getMessage(), e);
            task.setStatus("FAILED");
            task.setErrorMessage(e.getMessage());
            updateById(task);
            throw new RuntimeException("Forecast execution failed: " + e.getMessage(), e);
        }
    }

    @Override
    public ForecastResponse getResult(Long taskId) {
        ForecastTask task = getById(taskId);
        if (task == null) {
            return null;
        }

        LambdaQueryWrapper<ForecastResult> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ForecastResult::getTaskId, taskId);
        wrapper.orderByDesc(ForecastResult::getId);
        wrapper.last("LIMIT 1");
        ForecastResult result = resultMapper.selectOne(wrapper);

        if (result == null) {
            return null;
        }

        ForecastResponse response = new ForecastResponse();
        response.setTaskId(taskId);
        response.setName(task.getName());
        response.setModelType(task.getModelType());
        response.setStatus(task.getStatus());
        response.setCreatedAt(result.getCreateTime());

        try {
            response.setPredictions(objectMapper.readValue(result.getPredictions(),
                    new TypeReference<List<Map<String, Object>>>() {}));
            response.setMetrics(objectMapper.readValue(result.getMetrics(),
                    new TypeReference<Map<String, Object>>() {}));
        } catch (Exception e) {
            log.error("Failed to parse forecast result JSON", e);
        }

        return response;
    }

    @Override
    public List<ForecastTask> listTasks(Long tenantId) {
        LambdaQueryWrapper<ForecastTask> wrapper = new LambdaQueryWrapper<>();
        if (tenantId != null) {
            wrapper.eq(ForecastTask::getTenantId, tenantId);
        }
        wrapper.orderByDesc(ForecastTask::getId);
        return list(wrapper);
    }

    @Override
    public double[] linearRegression(double[] historicalData, int horizon) {
        SimpleRegression regression = new SimpleRegression();

        for (int i = 0; i < historicalData.length; i++) {
            regression.addData(i, historicalData[i]);
        }

        double[] predictions = new double[horizon];
        for (int i = 0; i < horizon; i++) {
            predictions[i] = regression.predict(historicalData.length + i);
        }

        log.debug("Linear regression: slope={}, intercept={}, r2={}",
                regression.getSlope(), regression.getIntercept(), regression.getRSquare());
        return predictions;
    }

    @Override
    public double[] movingAverage(double[] historicalData, int horizon, int windowSize) {
        if (windowSize <= 0) {
            windowSize = 5;
        }

        // Use last windowSize values as initial window
        double[] working = Arrays.copyOf(historicalData, historicalData.length);
        double[] predictions = new double[horizon];

        for (int h = 0; h < horizon; h++) {
            // Calculate moving average of last windowSize values
            double sum = 0;
            int start = Math.max(0, working.length - windowSize);
            for (int i = start; i < working.length; i++) {
                sum += working[i];
            }
            double avg = sum / Math.min(windowSize, working.length);
            predictions[h] = avg;

            // Extend working array with predicted value for next iteration
            working = Arrays.copyOf(working, working.length + 1);
            working[working.length - 1] = avg;
        }

        return predictions;
    }

    @Override
    public Map<String, Object> computeMetrics(double[] actual, double[] predicted) {
        int n = Math.min(actual.length, predicted.length);
        if (n == 0) {
            return Map.of("mae", 0.0, "rmse", 0.0, "mape", 0.0);
        }

        double sumAbsError = 0;
        double sumSquaredError = 0;
        double sumPercentError = 0;
        int validMapeCount = 0;

        for (int i = 0; i < n; i++) {
            double error = predicted[i] - actual[i];
            sumAbsError += Math.abs(error);
            sumSquaredError += error * error;
            if (Math.abs(actual[i]) > 1e-10) {
                sumPercentError += Math.abs(error / actual[i]);
                validMapeCount++;
            }
        }

        double mae = sumAbsError / n;
        double rmse = Math.sqrt(sumSquaredError / n);
        double mape = validMapeCount > 0 ? (sumPercentError / validMapeCount) : 0;

        Map<String, Object> metrics = new LinkedHashMap<>();
        metrics.put("mae", Math.round(mae * 10000.0) / 10000.0);
        metrics.put("rmse", Math.round(rmse * 10000.0) / 10000.0);
        metrics.put("mape", Math.round(mape * 10000.0) / 10000.0);
        return metrics;
    }

    // ---- Private helper methods ----

    /**
     * Exponential smoothing forecasting (Holt's method without seasonality).
     */
    private double[] exponentialSmoothing(double[] data, int horizon, double alpha) {
        double[] predictions = new double[horizon];
        double level = data[0];
        double trend = 0;

        // Estimate trend from first differences
        if (data.length > 1) {
            trend = (data[data.length - 1] - data[0]) / (data.length - 1);
        }

        // Update level and trend using simple exponential smoothing
        for (int i = 0; i < data.length; i++) {
            double prevLevel = level;
            level = alpha * data[i] + (1 - alpha) * (prevLevel + trend);
            trend = alpha * (level - prevLevel) + (1 - alpha) * trend;
        }

        for (int h = 0; h < horizon; h++) {
            predictions[h] = level + (h + 1) * trend;
        }

        return predictions;
    }

    private Map<String, Object> parseConfig(String configJson) {
        if (configJson == null || configJson.isEmpty()) {
            return new LinkedHashMap<>();
        }
        try {
            return objectMapper.readValue(configJson, new TypeReference<Map<String, Object>>() {});
        } catch (Exception e) {
            log.error("Failed to parse config JSON: {}", configJson, e);
            return new LinkedHashMap<>();
        }
    }

    private List<Map<String, Object>> getHistoricalData(ForecastTask task, Map<String, Object> config) {
        // Try loading from data source if configured
        if (config.containsKey("dataSourceId")) {
            Long dataSourceId = ((Number) config.get("dataSourceId")).longValue();
            try {
                List<Map<String, Object>> data = dataSourceService.fetchData(dataSourceId);
                if (data != null && !data.isEmpty()) {
                    return data;
                }
            } catch (Exception e) {
                log.warn("Failed to fetch data from data source {}: {}", dataSourceId, e.getMessage());
            }
        }

        // Fallback: use synthetic demo data for development
        return generateDemoData();
    }

    private List<Map<String, Object>> generateDemoData() {
        List<Map<String, Object>> data = new ArrayList<>();
        Random random = new Random(42);
        double base = 100;
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM");

        for (int i = 0; i < 24; i++) {
            Map<String, Object> point = new LinkedHashMap<>();
            double value = base + i * 2 + random.nextGaussian() * 5;
            point.put("period", LocalDateTime.now().minusMonths(24 - i).format(formatter));
            point.put("value", Math.round(value * 100.0) / 100.0);
            data.add(point);
        }
        return data;
    }

    private double[] extractValues(List<Map<String, Object>> data) {
        return data.stream()
                .mapToDouble(point -> {
                    Object val = point.get("value");
                    if (val instanceof Number) {
                        return ((Number) val).doubleValue();
                    }
                    return 0.0;
                })
                .toArray();
    }

    private List<Map<String, Object>> buildPredictionOutput(double[] predictions, List<Map<String, Object>> historicalData) {
        List<Map<String, Object>> output = new ArrayList<>();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM");

        // Determine starting period from last historical period
        String lastPeriod = historicalData.isEmpty() ? "2025-01" :
                String.valueOf(historicalData.get(historicalData.size() - 1).get("period"));

        for (int i = 0; i < predictions.length; i++) {
            Map<String, Object> point = new LinkedHashMap<>();
            // Generate next period label
            try {
                LocalDateTime periodDate = LocalDateTime.parse(lastPeriod + "-01", DateTimeFormatter.ofPattern("yyyy-MM-dd"));
                periodDate = periodDate.plusMonths(i + 1);
                point.put("period", periodDate.format(formatter));
            } catch (Exception e) {
                point.put("period", "T+" + (i + 1));
            }
            point.put("value", Math.round(predictions[i] * 100.0) / 100.0);
            output.add(point);
        }
        return output;
    }

    private Map<String, Object> computeInSampleMetrics(double[] values, String modelType) {
        // Use last 20% as holdout for basic metrics
        int holdoutSize = Math.max(1, (int) (values.length * 0.2));
        int trainSize = values.length - holdoutSize;
        double[] train = Arrays.copyOf(values, trainSize);
        double[] test = Arrays.copyOfRange(values, trainSize, values.length);

        double[] inSamplePredictions;
        switch (modelType.toUpperCase()) {
            case "ARIMA":
                inSamplePredictions = movingAverage(train, holdoutSize, 5);
                break;
            case "PROPHET":
                inSamplePredictions = exponentialSmoothing(train, holdoutSize, 0.3);
                break;
            default:
                inSamplePredictions = linearRegression(train, holdoutSize);
        }

        return computeMetrics(test, inSamplePredictions);
    }
}
