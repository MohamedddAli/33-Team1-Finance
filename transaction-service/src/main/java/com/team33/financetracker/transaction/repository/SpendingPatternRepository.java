package com.team33.financetracker.transaction.repository;

import com.team33.financetracker.transaction.adapter.Neo4jRecordAdapter;
import com.team33.financetracker.transaction.dto.CategoryRecommendationDTO;
import org.neo4j.driver.Driver;
import org.neo4j.driver.Result;
import org.neo4j.driver.Session;
import org.springframework.stereotype.Repository;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Repository
public class SpendingPatternRepository {

    private static final String RECOMMENDATIONS_CYPHER = """
            MATCH (target:UserNode {userId: $userId})-[:SPENT_ON]->(sharedCat:CategoryNode)
            MATCH (similar:UserNode)-[:SPENT_ON]->(sharedCat)
            WHERE similar.userId <> $userId
            MATCH (similar)-[r:SPENT_ON]->(recCat:CategoryNode)
            WHERE NOT (target)-[:SPENT_ON]->(recCat)
              AND ($categoryType IS NULL
                   OR recCat.categoryType = $categoryType
                   OR recCat.categoryTypeLegacy = $categoryType)
            WITH recCat,
                 count(DISTINCT similar) AS score,
                 avg(coalesce(r.totalAmount, 0.0)) AS averageAmount,
                 sum(coalesce(r.totalAmount, 0.0)) AS totalAmountSum
            RETURN recCat.name AS category,
                   coalesce(recCat.categoryTypeLegacy, recCat.categoryType) AS categoryType,
                   score,
                   averageAmount
            ORDER BY score DESC, totalAmountSum DESC
            LIMIT $limit
            """;

    private final Driver driver;
    private final Neo4jRecordAdapter adapter;

    public SpendingPatternRepository(Driver driver, Neo4jRecordAdapter adapter) {
        this.driver = driver;
        this.adapter = adapter;
    }

    public List<CategoryRecommendationDTO> findRecommendations(Long userId, Integer limit, String categoryType) {
        Map<String, Object> params = new HashMap<>();
        params.put("userId", userId);
        params.put("limit", limit);
        params.put("categoryType", categoryType);
        try (Session session = driver.session()) {
            return session.executeRead(tx -> {
                Result result = tx.run(RECOMMENDATIONS_CYPHER, params);
                return result.list(adapter::adapt);
            });
        }
    }
}
