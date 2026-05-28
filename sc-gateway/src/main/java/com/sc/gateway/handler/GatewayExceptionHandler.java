package com.sc.gateway.handler;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.web.reactive.error.ErrorWebExceptionHandler;
import org.springframework.cloud.gateway.support.NotFoundException;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Global exception handler for the API Gateway.
 * <p>
 * Catches exceptions thrown during filter chain processing (routing errors,
 * service unavailable, timeout, etc.) and returns a uniform JSON response
 * consistent with the platform's {@code R} wrapper format.
 * </p>
 */
@Slf4j
@Order(-1)
@RequiredArgsConstructor
@Component
public class GatewayExceptionHandler implements ErrorWebExceptionHandler {

    private final ObjectMapper objectMapper;

    @Override
    public Mono<Void> handle(ServerWebExchange exchange, Throwable ex) {
        ServerHttpResponse response = exchange.getResponse();

        // If the response is already committed, we cannot write to it
        if (response.isCommitted()) {
            return Mono.error(ex);
        }

        int code;
        String message;
        HttpStatus httpStatus;

        if (ex instanceof NotFoundException notFoundEx) {
            code = HttpStatus.SERVICE_UNAVAILABLE.value();
            message = "Service unavailable: " + notFoundEx.getReason();
            httpStatus = HttpStatus.SERVICE_UNAVAILABLE;
        } else if (ex instanceof ResponseStatusException statusEx) {
            code = statusEx.getStatusCode().value();
            message = statusEx.getReason() != null ? statusEx.getReason() : statusEx.getMessage();
            httpStatus = statusEx.getStatusCode();
        } else if (ex instanceof java.util.concurrent.TimeoutException) {
            code = HttpStatus.GATEWAY_TIMEOUT.value();
            message = "Gateway request timeout";
            httpStatus = HttpStatus.GATEWAY_TIMEOUT;
        } else {
            code = HttpStatus.INTERNAL_SERVER_ERROR.value();
            message = "Internal gateway error";
            httpStatus = HttpStatus.INTERNAL_SERVER_ERROR;
            log.error("Unexpected gateway error: {}", ex.getMessage(), ex);
        }

        response.setStatusCode(httpStatus);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("code", code);
        body.put("msg", message);
        body.put("data", null);

        byte[] bytes;
        try {
            bytes = objectMapper.writeValueAsBytes(body);
        } catch (JsonProcessingException e) {
            bytes = ("{\"code\":500,\"msg\":\"Internal gateway error\",\"data\":null}")
                    .getBytes(StandardCharsets.UTF_8);
        }

        DataBuffer buffer = response.bufferFactory().wrap(bytes);
        return response.writeWith(Mono.just(buffer));
    }
}
