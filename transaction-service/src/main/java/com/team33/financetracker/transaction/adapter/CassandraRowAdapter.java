package com.team33.financetracker.transaction.adapter;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.stereotype.Component;

@Component
public class CassandraRowAdapter {

    public Map<String, Object> adapt(Map<String, Object> row) {
        return row == null ? new LinkedHashMap<>() : new LinkedHashMap<>(row);
    }
}
