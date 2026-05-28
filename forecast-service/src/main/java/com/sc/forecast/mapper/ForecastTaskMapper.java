package com.sc.forecast.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sc.forecast.entity.ForecastTask;
import org.apache.ibatis.annotations.Mapper;

/**
 * Mapper for ForecastTask entity.
 */
@Mapper
public interface ForecastTaskMapper extends BaseMapper<ForecastTask> {
}
