package com.team33.financetracker.transaction.observability;

import java.util.Arrays;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

@Aspect
@Component
public class RabbitMessagingLoggingAspect {

    private static final Logger log = LoggerFactory.getLogger(RabbitMessagingLoggingAspect.class);

    @Around("execution(* org.springframework.amqp.rabbit.core.RabbitTemplate.convertAndSend(..))")
    public Object logPublish(ProceedingJoinPoint joinPoint) throws Throwable {
        String routingKey = extractRoutingKey(joinPoint.getArgs());
        MDC.put("routingKey", routingKey);
        try {
            log.info("Published {} for event={}", routingKey, routingKey);
            return joinPoint.proceed();
        } finally {
            MDC.remove("routingKey");
        }
    }

    @Around("@annotation(rabbitListener)")
    public Object logConsume(ProceedingJoinPoint joinPoint, RabbitListener rabbitListener) throws Throwable {
        Message message = findMessage(joinPoint.getArgs());
        String routingKey = message != null
                ? message.getMessageProperties().getReceivedRoutingKey()
                : "unknown";
        if (routingKey == null || routingKey.isBlank()) {
            routingKey = "unknown";
        }
        applyMessageMdc(message, routingKey);
        try {
            log.info("Consuming {} for event={}", routingKey, routingKey);
            Object result = joinPoint.proceed();
            log.info("Processed {} for event={}", routingKey, routingKey);
            return result;
        } catch (Exception exception) {
            log.error("Failed to process {}: {}", routingKey, exception.getMessage());
            throw exception;
        } finally {
            MDC.clear();
        }
    }

    private static String extractRoutingKey(Object[] args) {
        if (args.length >= 2 && args[1] instanceof String routingKey) {
            return routingKey;
        }
        if (args.length >= 1 && args[0] instanceof String routingKey) {
            return routingKey;
        }
        return "unknown";
    }

    private static Message findMessage(Object[] args) {
        return Arrays.stream(args)
                .filter(Message.class::isInstance)
                .map(Message.class::cast)
                .findFirst()
                .orElse(null);
    }

    private static void applyMessageMdc(Message message, String routingKey) {
        MDC.put("routingKey", routingKey);
        if (message == null) {
            return;
        }
        Object correlationId = message.getMessageProperties().getHeaders().get("X-Correlation-ID");
        if (correlationId == null) {
            correlationId = message.getMessageProperties().getCorrelationId();
        }
        if (correlationId != null) {
            MDC.put("correlationId", String.valueOf(correlationId));
        }
    }
}

