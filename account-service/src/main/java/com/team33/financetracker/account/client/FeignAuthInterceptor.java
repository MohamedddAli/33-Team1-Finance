package com.team33.financetracker.account.client;

import feign.RequestInterceptor;
import feign.RequestTemplate;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * Forwards the incoming Authorization header to every outbound Feign call so
 * downstream services (e.g. transaction-service, user-service) can authenticate
 * the request as the original user.
 *
 * NOTE for future RabbitMQ consumer / scheduled-job work (Ahmed/George scope):
 * when there is no incoming HTTP request (RequestContextHolder returns null),
 * this interceptor is a no-op. Background Feign calls will reach downstream
 * services without an Authorization header and will receive 401. Those code
 * paths will need their own service-to-service token strategy.
 */
@Component
public class FeignAuthInterceptor implements RequestInterceptor {

    private static final Logger log = LoggerFactory.getLogger(FeignAuthInterceptor.class);

    @Override
    public void apply(RequestTemplate template) {
        String correlationId = MDC.get("correlationId");
        if (correlationId != null && !correlationId.isBlank()) {
            template.header("X-Correlation-ID", correlationId);
        }

        ServletRequestAttributes attributes =
                (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();

        if (attributes == null) {
            return; // no request context (e.g. background job) — let downstream handle auth
        }

        HttpServletRequest request = attributes.getRequest();
        String authHeader = request.getHeader("Authorization");

        if (authHeader != null && !authHeader.isBlank()) {
            template.header("Authorization", authHeader);
        }
        log.info("Feign call starting method={} url={}", template.method(), template.url());
    }
}
