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
            MATCH (target)-[:SPENT_ON|HAS_SPENDING_PATTERN]->(sharedCat)
            WHERE coalesce(target.userId, target.id, target.user_id) = $userId
            MATCH (similar)-[:SPENT_ON|HAS_SPENDING_PATTERN]->(sharedCat)
            WHERE coalesce(similar.userId, similar.id, similar.user_id) <> $userId
            MATCH (similar)-[r:SPENT_ON|HAS_SPENDING_PATTERN]->(recCat)
            WHERE NOT (target)-[:SPENT_ON|HAS_SPENDING_PATTERN]->(recCat)
              AND ($categoryType IS NULL
                   OR recCat.categoryType = $categoryType
                   OR recCat.categoryTypeLegacy = $categoryType
                   OR recCat.type = $categoryType)
            WITH recCat,
                 count(DISTINCT similar) AS score,
                 avg(coalesce(r.totalAmount, 0.0)) AS averageAmount,
                 sum(coalesce(r.totalAmount, 0.0)) AS totalAmountSum
            RETURN coalesce(recCat.name, recCat.categoryName, recCat.category) AS category,
                   coalesce(recCat.categoryTypeLegacy, recCat.categoryType, recCat.type) AS categoryType,
                   score,
                   averageAmount
            ORDER BY score DESC, totalAmountSum DESC
            LIMIT $limit
            """;

    private static final String POPULAR_CATEGORY_FALLBACK_CYPHER = """
            MATCH ()-[r:SPENT_ON|HAS_SPENDING_PATTERN]->(recCat)
            WHERE ($categoryType IS NULL
                   OR recCat.categoryType = $categoryType
                   OR recCat.categoryTypeLegacy = $categoryType
                   OR recCat.type = $categoryType)
              AND NOT EXISTS {
                  MATCH (target)-[:SPENT_ON|HAS_SPENDING_PATTERN]->(recCat)
                  WHERE coalesce(target.userId, target.id, target.user_id) = $userId
              }
            WITH recCat,
                 count(r) AS score,
                 avg(coalesce(r.totalAmount, 0.0)) AS averageAmount,
                 sum(coalesce(r.totalAmount, 0.0)) AS totalAmountSum
            RETURN coalesce(recCat.name, recCat.categoryName, recCat.category) AS category,
                   coalesce(recCat.categoryTypeLegacy, recCat.categoryType, recCat.type) AS categoryType,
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
                List<CategoryRecommendationDTO> recommendations = result.list(adapter::adapt);
                if (!recommendations.isEmpty()) {
                    return recommendations;
                }
                Result fallback = tx.run(POPULAR_CATEGORY_FALLBACK_CYPHER, params);
                return fallback.list(adapter::adapt);
            });
        }
    }

    public boolean hasUserPatternData(Long userId) {
        Map<String, Object> params = new HashMap<>();
        params.put("userId", userId);
        try (Session session = driver.session()) {
            return session.executeRead(tx -> tx.run("""
                    MATCH (u)-[r]->(c)
                    WHERE coalesce(u.userId, u.id, u.user_id) = $userId
                      AND coalesce(c.name, c.categoryName, c.category) IS NOT NULL
                    RETURN count(r) > 0 AS hasPatterns
                    """, params).single().get("hasPatterns").asBoolean(false));
        } catch (Exception exception) {
            return false;
        }
    }
}
