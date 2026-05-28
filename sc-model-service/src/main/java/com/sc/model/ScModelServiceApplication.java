package com.sc.model;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * AI Model Provider Management Service.
 * <p>
 * Manages AI model providers, local models, routing rules, and provider connectivity.
 * Supports OpenAI-compatible API format for all providers (OpenAI, DeepSeek, Tongyi, Ollama).
 */
@SpringBootApplication
@ComponentScan(basePackages = {"com.sc.model", "com.sc.common"})
@MapperScan("com.sc.model.mapper")
@EnableScheduling
public class ScModelServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(ScModelServiceApplication.class, args);
    }
}
