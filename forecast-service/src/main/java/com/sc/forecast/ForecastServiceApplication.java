package com.sc.forecast;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Prediction and Forecasting Service.
 * <p>
 * Provides multiple forecasting methods: linear regression, ARIMA-like time series,
 * and LLM-based forecasting. Manages forecast tasks, data sources, and results.
 */
@SpringBootApplication
@ComponentScan(basePackages = {"com.sc.forecast", "com.sc.common"})
@MapperScan("com.sc.forecast.mapper")
@EnableScheduling
@EnableAsync
public class ForecastServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(ForecastServiceApplication.class, args);
    }
}
