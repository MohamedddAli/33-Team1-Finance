package com.team33.financetracker.gateway.filter;

import com.team33.financetracker.gateway.security.JwtService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.util.UUID;

@Component
public class JwtGatewayFilter implements GlobalFilter, Ordered {

    private static final Logger log = LoggerFactory.getLogger(JwtGatewayFilter.class);

    private final JwtService jwtService;

    public JwtGatewayFilter(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String path = exchange.getRequest().getURI().getPath();
        String incomingCorrelationId = exchange.getRequest().getHeaders().getFirst("X-Correlation-ID");
        final String correlationId = (incomingCorrelationId == null || incomingCorrelationId.isBlank())
                ? UUID.randomUUID().toString()
                : incomingCorrelationId;

        // Pass-through /api/auth/**
        if (path.startsWith("/api/auth/")) {
            ServerWebExchange mutatedExchange = exchange.mutate()
                    .request(r -> r.headers(headers -> headers.set("X-Correlation-ID", correlationId)))
                    .build();
            mutatedExchange.getResponse().getHeaders().set("X-Correlation-ID", correlationId);
            return chain.filter(mutatedExchange);
        }

        String authHeader = exchange.getRequest().getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
            return exchange.getResponse().setComplete();
        }

        String token = authHeader.substring(7);

        return Mono.fromCallable(() -> jwtService.validateAndExtract(token))
                .subscribeOn(Schedulers.boundedElastic())
                .flatMap(parsedToken -> {
                    ServerWebExchange mutatedExchange = exchange.mutate()
                            .request(r -> r.headers(headers -> {
                                headers.set("X-User-Id", String.valueOf(parsedToken.uid()));
                                headers.set("X-User-Role", parsedToken.role());
                                headers.set("X-Correlation-ID", correlationId);
                            }))
                            .build();
                    mutatedExchange.getResponse().getHeaders().set("X-Correlation-ID", correlationId);
                    return chain.filter(mutatedExchange);
                })
                .onErrorResume(e -> {
                    log.error("JWT validation failed: {}", e.getMessage());
                    exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
                    return exchange.getResponse().setComplete();
                });
    }

    @Override
    public int getOrder() {
        return -1;
    }
}
