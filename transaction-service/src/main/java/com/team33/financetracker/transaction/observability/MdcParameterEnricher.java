package com.team33.financetracker.transaction.observability;

import java.util.ArrayList;
import java.util.List;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.reflect.MethodSignature;
import org.slf4j.MDC;

final class MdcParameterEnricher {

    private MdcParameterEnricher() {
    }

    static List<String> enrich(ProceedingJoinPoint joinPoint) {
        List<String> keys = new ArrayList<>();
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        String[] names = signature.getParameterNames();
        Object[] args = joinPoint.getArgs();
        if (names == null) {
            return keys;
        }
        for (int i = 0; i < names.length; i++) {
            if (args[i] == null) {
                continue;
            }
            String key = mdcKeyFor(names[i]);
            if (key != null) {
                MDC.put(key, String.valueOf(args[i]));
                keys.add(key);
            }
        }
        return keys;
    }

    static void clear(List<String> keys) {
        keys.forEach(MDC::remove);
    }

    private static String mdcKeyFor(String parameterName) {
        return switch (parameterName) {
            case "userId" -> "userId";
            case "accountId" -> "accountId";
            case "transactionId" -> "transactionId";
            case "budgetId" -> "budgetId";
            case "reportId" -> "reportId";
            case "routingKey" -> "routingKey";
            default -> null;
        };
    }
}

