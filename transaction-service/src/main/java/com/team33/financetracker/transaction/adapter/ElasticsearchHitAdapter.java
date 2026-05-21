package com.team33.financetracker.transaction.adapter;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.stereotype.Component;

@Component
public class ElasticsearchHitAdapter {

    public Map<String, Object> adapt(Object hit) {
        Map<String, Object> result = new LinkedHashMap<>();
        if (hit == null) {
            return result;
        }
        result.put("source", hit);
        return result;
    }
}
