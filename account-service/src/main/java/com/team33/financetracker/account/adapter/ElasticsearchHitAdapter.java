package com.team33.financetracker.account.adapter;

import java.util.Map;

public class ElasticsearchHitAdapter {
    public Map<String, Object> toMap(Map<String, Object> hit) {
        return hit == null ? Map.of() : hit;
    }
}
