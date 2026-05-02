package com.team33.financetracker.transaction.adapter;

import com.team33.financetracker.transaction.dto.CategoryRecommendationDTO;
import org.neo4j.driver.Record;
import org.neo4j.driver.Value;
import org.springframework.stereotype.Component;

@Component
public class Neo4jRecordAdapter {

    public CategoryRecommendationDTO adapt(Record record) {
        String category = stringOrNull(record.get("category"));
        String categoryType = stringOrNull(record.get("categoryType"));
        long score = record.get("score").asLong(0L);
        double averageAmount = record.get("averageAmount").asDouble(0.0);
        return new CategoryRecommendationDTO(category, categoryType, score, averageAmount);
    }

    private String stringOrNull(Value value) {
        return value == null || value.isNull() ? null : value.asString();
    }
}
