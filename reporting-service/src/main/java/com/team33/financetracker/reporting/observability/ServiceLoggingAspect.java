package com.team33.financetracker.reporting.observability;

import java.util.List;
import java.util.Locale;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Service;

@Aspect
@Component
public class ServiceLoggingAspect {

    private static final Logger log = LoggerFactory.getLogger(ServiceLoggingAspect.class);
    private static final long SLOW_THRESHOLD_MS = 1000L;

    @Around("(within(com.team33.financetracker.reporting.service..*) || within(com.team33.financetracker.reporting.audit..*)) && @within(org.springframework.stereotype.Service)")
    public Object logService(ProceedingJoinPoint joinPoint) throws Throwable {
        String className = joinPoint.getTarget().getClass().getSimpleName();
        String methodName = joinPoint.getSignature().getName();
        List<String> mdcKeys = MdcParameterEnricher.enrich(joinPoint);

        log.info("Executing service {}.{}", className, methodName);
        long startMs = System.currentTimeMillis();
        try {
            Object result = joinPoint.proceed();
            if (isWriteOperation(methodName)) {
                log.info("{} {} saved with status=completed", entityName(className), methodName);
            } else {
                log.info("Completed service {}.{}", className, methodName);
            }
            return result;
        } catch (Exception exception) {
            log.warn("Service {}.{} failed: {}", className, methodName, exception.getMessage());
            throw exception;
        } finally {
            MdcParameterEnricher.clear(mdcKeys);
            long elapsedMs = System.currentTimeMillis() - startMs;
            if (elapsedMs > SLOW_THRESHOLD_MS) {
                log.warn("Slow service {}.{} took {}ms", className, methodName, elapsedMs);
            }
        }
    }

    private static boolean isWriteOperation(String methodName) {
        String lower = methodName.toLowerCase(Locale.ROOT);
        return lower.contains("save")
                || lower.contains("create")
                || lower.contains("update")
                || lower.contains("register")
                || lower.contains("delete")
                || lower.contains("complete")
                || lower.contains("void")
                || lower.contains("login");
    }

    private static String entityName(String serviceClassName) {
        if (serviceClassName.endsWith("Service")) {
            return serviceClassName.substring(0, serviceClassName.length() - "Service".length());
        }
        return serviceClassName;
    }
}

