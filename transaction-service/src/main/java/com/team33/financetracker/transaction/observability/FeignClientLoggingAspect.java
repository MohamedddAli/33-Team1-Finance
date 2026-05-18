package com.team33.financetracker.transaction.observability;

import feign.FeignException;
import java.util.Arrays;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Aspect
@Component
public class FeignClientLoggingAspect {

    private static final Logger log = LoggerFactory.getLogger(FeignClientLoggingAspect.class);

    @Around("@within(org.springframework.cloud.openfeign.FeignClient)")
    public Object logFeignCall(ProceedingJoinPoint joinPoint) throws Throwable {
        String client = joinPoint.getSignature().getDeclaringType().getSimpleName();
        String method = joinPoint.getSignature().getName();
        log.info("Calling {}.{} with args={}", client, method, Arrays.toString(joinPoint.getArgs()));
        try {
            Object result = joinPoint.proceed();
            log.info("{}.{} returned successfully", client, method);
            return result;
        } catch (FeignException exception) {
            log.warn("Feign call to {} failed: {}", client, exception.getMessage());
            throw exception;
        }
    }
}

