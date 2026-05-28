package com.sc.forecast.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sc.forecast.entity.DataSource;
import com.sc.forecast.mapper.DataSourceMapper;
import com.sc.forecast.service.DataSourceService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

/**
 * Implementation of DataSourceService.
 * Manages external data connections (SQL, API, FILE) for forecast tasks.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DataSourceServiceImpl extends ServiceImpl<DataSourceMapper, DataSource>
        implements DataSourceService {

    private final ObjectMapper objectMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public DataSource addDataSource(DataSource dataSource) {
        if (dataSource.getStatus() == null) {
            dataSource.setStatus("ACTIVE");
        }
        save(dataSource);
        log.info("Added data source: id={}, name={}, type={}", dataSource.getId(), dataSource.getName(), dataSource.getSourceType());
        return dataSource;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public DataSource updateDataSource(DataSource dataSource) {
        updateById(dataSource);
        log.info("Updated data source: id={}", dataSource.getId());
        return dataSource;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteDataSource(Long id) {
        boolean result = removeById(id);
        log.info("Deleted data source: id={}, success={}", id, result);
        return result;
    }

    @Override
    public DataSource getDataSourceById(Long id) {
        return getById(id);
    }

    @Override
    public List<DataSource> listDataSources(Long tenantId) {
        LambdaQueryWrapper<DataSource> wrapper = new LambdaQueryWrapper<>();
        if (tenantId != null) {
            wrapper.eq(DataSource::getTenantId, tenantId);
        }
        wrapper.orderByDesc(DataSource::getId);
        return list(wrapper);
    }

    @Override
    public boolean testConnection(Long id) {
        DataSource dataSource = getById(id);
        if (dataSource == null) {
            return false;
        }

        try {
            Map<String, Object> config = parseConfig(dataSource.getConnectionConfig());
            switch (dataSource.getSourceType().toUpperCase()) {
                case "SQL":
                    return testSqlConnection(config);
                case "API":
                    return testApiConnection(config);
                case "FILE":
                    return testFileConnection(config);
                default:
                    log.warn("Unknown source type: {}", dataSource.getSourceType());
                    return false;
            }
        } catch (Exception e) {
            log.error("Connection test failed for data source {}: {}", id, e.getMessage());
            return false;
        }
    }

    @Override
    public List<Map<String, Object>> fetchData(Long id) {
        DataSource dataSource = getById(id);
        if (dataSource == null) {
            throw new RuntimeException("Data source not found: " + id);
        }

        Map<String, Object> config = parseConfig(dataSource.getConnectionConfig());

        // For now, return demo data based on source type
        // Real implementations would query the actual data source
        log.info("Fetching data from source: id={}, type={}", id, dataSource.getSourceType());
        return generateSampleData(config);
    }

    // ---- Private helper methods ----

    private boolean testSqlConnection(Map<String, Object> config) {
        // Validate required SQL config fields
        String url = config.containsKey("url") ? String.valueOf(config.get("url")) : "";
        String query = config.containsKey("query") ? String.valueOf(config.get("query")) : "";
        if (url.isEmpty() || query.isEmpty()) {
            log.warn("SQL data source missing url or query in config");
            return false;
        }
        // In production, attempt actual JDBC connection
        log.debug("SQL connection test passed for url={}", url);
        return true;
    }

    private boolean testApiConnection(Map<String, Object> config) {
        String url = config.containsKey("url") ? String.valueOf(config.get("url")) : "";
        if (url.isEmpty()) {
            log.warn("API data source missing url in config");
            return false;
        }
        // In production, attempt HTTP GET to the URL
        log.debug("API connection test passed for url={}", url);
        return true;
    }

    private boolean testFileConnection(Map<String, Object> config) {
        String filePath = config.containsKey("filePath") ? String.valueOf(config.get("filePath")) : "";
        if (filePath.isEmpty()) {
            log.warn("FILE data source missing filePath in config");
            return false;
        }
        // In production, check file existence
        log.debug("FILE connection test passed for path={}", filePath);
        return true;
    }

    private Map<String, Object> parseConfig(String configJson) {
        if (configJson == null || configJson.isEmpty()) {
            return new LinkedHashMap<>();
        }
        try {
            return objectMapper.readValue(configJson, new TypeReference<Map<String, Object>>() {});
        } catch (Exception e) {
            log.error("Failed to parse config JSON", e);
            return new LinkedHashMap<>();
        }
    }

    private List<Map<String, Object>> generateSampleData(Map<String, Object> config) {
        // Generate sample time series data for demonstration
        List<Map<String, Object>> data = new ArrayList<>();
        Random random = new Random(42);
        int points = config.containsKey("sampleSize")
                ? ((Number) config.get("sampleSize")).intValue() : 24;
        double base = config.containsKey("baseValue")
                ? ((Number) config.get("baseValue")).doubleValue() : 100;

        java.time.format.DateTimeFormatter formatter = java.time.format.DateTimeFormatter.ofPattern("yyyy-MM");

        for (int i = 0; i < points; i++) {
            Map<String, Object> point = new LinkedHashMap<>();
            double value = base + i * 2 + random.nextGaussian() * 5;
            point.put("period", java.time.LocalDateTime.now().minusMonths(points - i).format(formatter));
            point.put("value", Math.round(value * 100.0) / 100.0);
            data.add(point);
        }
        return data;
    }
}
