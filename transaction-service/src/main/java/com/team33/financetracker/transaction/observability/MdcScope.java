package com.team33.financetracker.transaction.observability;

import org.slf4j.MDC;

public final class MdcScope implements AutoCloseable {

    private final String key;

    private MdcScope(String key) {
        this.key = key;
    }

    public static MdcScope put(String key, Object value) {
        if (value != null) {
            MDC.put(key, String.valueOf(value));
        }
        return new MdcScope(key);
    }

    @Override
    public void close() {
        MDC.remove(key);
    }
}

