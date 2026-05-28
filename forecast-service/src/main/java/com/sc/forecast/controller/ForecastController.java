package com.sc.forecast.controller;

import com.sc.common.core.domain.R;
import com.sc.forecast.dto.ForecastRequest;
import com.sc.forecast.dto.ForecastResponse;
import com.sc.forecast.entity.DataSource;
import com.sc.forecast.entity.ForecastTask;
import com.sc.forecast.service.DataSourceService;
import com.sc.forecast.service.ForecastService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * REST API for forecast operations.
 * Provides endpoints for managing forecast tasks, data sources, and retrieving results.
 */
@RestController
@RequestMapping("/api/forecast")
@RequiredArgsConstructor
public class ForecastController {

    private final ForecastService forecastService;
    private final DataSourceService dataSourceService;

    // ---- Forecast Task endpoints ----

    /**
     * Create a new forecast task.
     */
    @PostMapping("/tasks")
    public R<ForecastTask> createTask(@RequestBody ForecastRequest request) {
        return R.success(forecastService.createTask(request));
    }

    /**
     * Execute a forecast task by ID.
     */
    @PostMapping("/tasks/{id}/execute")
    public R<ForecastResponse> executeTask(@PathVariable Long id) {
        return R.success(forecastService.executeTask(id));
    }

    /**
     * Get the latest result for a forecast task.
     */
    @GetMapping("/tasks/{id}/results")
    public R<ForecastResponse> getResults(@PathVariable Long id) {
        ForecastResponse response = forecastService.getResult(id);
        if (response == null) {
            return R.error("No results found for task: " + id);
        }
        return R.success(response);
    }

    /**
     * List all forecast tasks for a tenant.
     */
    @GetMapping("/tasks")
    public R<List<ForecastTask>> listTasks(@RequestParam(required = false) Long tenantId) {
        return R.success(forecastService.listTasks(tenantId));
    }

    /**
     * Get a specific forecast task by ID.
     */
    @GetMapping("/tasks/{id}")
    public R<ForecastTask> getTask(@PathVariable Long id) {
        ForecastTask task = forecastService.getById(id);
        if (task == null) {
            return R.error("Task not found: " + id);
        }
        return R.success(task);
    }

    // ---- Data Source endpoints ----

    /**
     * Add a new data source.
     */
    @PostMapping("/datasources")
    public R<DataSource> addDataSource(@RequestBody DataSource dataSource) {
        return R.success(dataSourceService.addDataSource(dataSource));
    }

    /**
     * Update an existing data source.
     */
    @PutMapping("/datasources")
    public R<DataSource> updateDataSource(@RequestBody DataSource dataSource) {
        return R.success(dataSourceService.updateDataSource(dataSource));
    }

    /**
     * Delete a data source by ID.
     */
    @DeleteMapping("/datasources/{id}")
    public R<Boolean> deleteDataSource(@PathVariable Long id) {
        return R.success(dataSourceService.deleteDataSource(id));
    }

    /**
     * Get a data source by ID.
     */
    @GetMapping("/datasources/{id}")
    public R<DataSource> getDataSource(@PathVariable Long id) {
        return R.success(dataSourceService.getDataSourceById(id));
    }

    /**
     * List all data sources for a tenant.
     */
    @GetMapping("/datasources")
    public R<List<DataSource>> listDataSources(@RequestParam(required = false) Long tenantId) {
        return R.success(dataSourceService.listDataSources(tenantId));
    }

    /**
     * Test connectivity of a data source.
     */
    @PostMapping("/datasources/{id}/test")
    public R<Boolean> testDataSource(@PathVariable Long id) {
        return R.success(dataSourceService.testConnection(id));
    }

    /**
     * Fetch data from a data source.
     */
    @GetMapping("/datasources/{id}/data")
    public R<List<Map<String, Object>>> fetchData(@PathVariable Long id) {
        return R.success(dataSourceService.fetchData(id));
    }
}
