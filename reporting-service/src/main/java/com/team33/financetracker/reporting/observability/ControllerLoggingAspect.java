package com.team33.financetracker.reporting.observability;

import jakarta.servlet.http.HttpServletRequest;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

@Aspect
@Component
public class ControllerLoggingAspect {

    private static final Logger log = LoggerFactory.getLogger(ControllerLoggingAspect.class);
    private static final long SLOW_THRESHOLD_MS = 1000L;

    @Around("within(com.team33.financetracker.reporting.controller..*) || within(com.team33.financetracker.reporting.messaging..*)")
    public Object logController(ProceedingJoinPoint joinPoint) throws Throwable {
        Class<?> targetClass = joinPoint.getTarget().getClass();
        if (!targetClass.isAnnotationPresent(RestController.class)
                && !targetClass.isAnnotationPresent(Controller.class)) {
            return joinPoint.proceed();
        }

        String className = targetClass.getSimpleName();
        String methodName = joinPoint.getSignature().getName();
        HttpServletRequest request = currentRequest();
        String httpMethod = request != null ? request.getMethod() : "N/A";
        String path = request != null ? request.getRequestURI() : className + "." + methodName;

        log.info("Received {} {}", httpMethod, path);
        long startMs = System.currentTimeMillis();
        try {
            Object result = joinPoint.proceed();
            int status = resolveStatus(result);
            log.info("Returning {} for {} {}", status, httpMethod, path);
            return result;
        } catch (Exception exception) {
            log.warn("Controller {}.{} failed: {}", className, methodName, exception.getMessage());
            throw exception;
        } finally {
            long elapsedMs = System.currentTimeMillis() - startMs;
            if (elapsedMs > SLOW_THRESHOLD_MS) {
                log.warn("Slow controller {}.{} took {}ms", className, methodName, elapsedMs);
            }
        }
    }

    private static HttpServletRequest currentRequest() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes) {
            return attributes.getRequest();
        }
        return null;
    }

    private static int resolveStatus(Object result) {
        if (result instanceof ResponseEntity<?> responseEntity) {
            return responseEntity.getStatusCode().value();
        }
        return 200;
    }
}

