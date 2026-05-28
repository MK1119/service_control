package com.sc.forecast.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Forecast task entity.
 * Represents a forecasting job with its configuration, status, and metadata.
 */
@Data
@TableName("forecast_task")
public class ForecastTask implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    /** Tenant ID for multi-tenancy */
    private Long tenantId;

    /** Task name */
    private String name;

    /** Task type: SALES, DEMAND, INVENTORY, TREND */
    private String taskType;

    /** Forecasting model type: LINEAR, ARIMA, PROPHET, LLM */
    private String modelType;

    /** Task configuration as JSON (horizon, intervals, parameters, etc.) */
    private String config;

    /** Task status: PENDING, RUNNING, COMPLETED, FAILED */
    private String status;

    /** Error message if task failed */
    private String errorMessage;

    /** Logical deletion flag */
    @TableLogic
    private Integer deleted;

    /** Create time */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /** Update time */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
