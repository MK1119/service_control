package com.sc.knowledge;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@MapperScan("com.sc.knowledge.mapper")
@EnableConfigurationProperties
@EnableAsync
public class ScKnowledgeServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(ScKnowledgeServiceApplication.class, args);
    }
}
