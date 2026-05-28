package com.sc.forecast.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Forecast result entity.
 * Stores prediction outputs and quality metrics for a completed forecast task.
 */
@Data
@TableName("forecast_result")
public class ForecastResult implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    /** Associated forecast task ID */
    private Long taskId;

    /** Prediction values as JSON array: [{"period": "2025-01", "value": 123.45, "lower": 110, "upper": 140}] */
    private String predictions;

    /** Forecast quality metrics as JSON: {"mae": 5.2, "rmse": 6.1, "mape": 0.08} */
    private String metrics;

    /** Create time */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
