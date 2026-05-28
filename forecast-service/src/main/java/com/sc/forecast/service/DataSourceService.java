package com.sc.forecast.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.sc.forecast.entity.DataSource;

import java.util.List;
import java.util.Map;

/**
 * Service for managing external data sources used by forecast tasks.
 */
public interface DataSourceService extends IService<DataSource> {

    /**
     * Add a new data source.
     *
     * @param dataSource the data source configuration
     * @return the created data source
     */
    DataSource addDataSource(DataSource dataSource);

    /**
     * Update an existing data source.
     *
     * @param dataSource the data source to update
     * @return the updated data source
     */
    DataSource updateDataSource(DataSource dataSource);

    /**
     * Delete a data source by ID.
     *
     * @param id the data source ID
     * @return true if successful
     */
    boolean deleteDataSource(Long id);

    /**
     * Get a data source by ID.
     *
     * @param id the data source ID
     * @return the data source, or null
     */
    DataSource getDataSourceById(Long id);

    /**
     * List all data sources for a tenant.
     *
     * @param tenantId the tenant ID
     * @return list of data sources
     */
    List<DataSource> listDataSources(Long tenantId);

    /**
     * Test connectivity of a data source.
     *
     * @param id the data source ID
     * @return true if connection is successful
     */
    boolean testConnection(Long id);

    /**
     * Fetch historical data from a data source.
     *
     * @param id the data source ID
     * @return list of historical data points as maps with "period" and "value" keys
     */
    List<Map<String, Object>> fetchData(Long id);
}
