package com.sc.gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

/**
 * API Gateway application entry point.
 * <p>
 * Provides unified entry for all upstream clients, handling routing,
 * authentication, rate-limiting and tenant isolation.
 * </p>
 */
@SpringBootApplication
@EnableDiscoveryClient
@ConfigurationPropertiesScan
public class ScGatewayApplication {

    public static void main(String[] args) {
        SpringApplication.run(ScGatewayApplication.class, args);
    }
}
