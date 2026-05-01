package com.team33.financetracker.transaction.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.data.neo4j.core.Neo4jClient;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;

@Service
public class TransactionPatternService {

    private final Neo4jClient neo4jClient;
    private final ObjectMapper objectMapper;

    public TransactionPatternService(Neo4jClient neo4jClient, ObjectMapper objectMapper) {
        this.neo4jClient = neo4jClient;
        this.objectMapper = objectMapper;
    }

    public boolean recordSpendingPattern(Long transactionId, Long userId, String userName, String preferencesJson,
                                         String categoryName, String categoryType, Double amount, LocalDateTime txDate) {
        
        String currencyPreference = "USD"; // Default
        if (preferencesJson != null && !preferencesJson.isEmpty()) {
            try {
                Map<String, Object> prefs = objectMapper.readValue(preferencesJson, Map.class);
                if (prefs.containsKey("currencyPreference")) {
                    currencyPreference = String.valueOf(prefs.get("currencyPreference"));
                }
            } catch (JsonProcessingException e) {
                // Ignore and use default
            }
        }

        String cypher = "" +
                "MERGE (u:UserNode {userId: $userId}) " +
                "SET u.name = $userName, u.currencyPreference = $currencyPreference " +
                "MERGE (c:CategoryNode {name: $categoryName}) " +
                "SET c.categoryType = $categoryType " +
                "MERGE (u)-[r:SPENT_ON]->(c) " +
                "WITH r, $transactionId AS txId, $amount AS amount, $txDate AS txDate, " +
                "     CASE WHEN r.recorded_transaction_ids IS NULL THEN true " +
                "          WHEN NOT txId IN r.recorded_transaction_ids THEN true " +
                "          ELSE false END AS isNewTx " +
                "SET r.transactionCount = coalesce(r.transactionCount, 0) + (CASE WHEN isNewTx THEN 1 ELSE 0 END), " +
                "    r.totalAmount = coalesce(r.totalAmount, 0.0) + (CASE WHEN isNewTx THEN amount ELSE 0.0 END), " +
                "    r.lastTransactionDate = CASE WHEN isNewTx THEN txDate ELSE r.lastTransactionDate END, " +
                "    r.recorded_transaction_ids = coalesce(r.recorded_transaction_ids, []) + (CASE WHEN isNewTx THEN [txId] ELSE [] END) " +
                "RETURN isNewTx";

        Optional<Boolean> result = neo4jClient.query(cypher)
                .bind(transactionId).to("transactionId")
                .bind(userId).to("userId")
                .bind(userName == null ? "Unknown" : userName).to("userName")
                .bind(currencyPreference).to("currencyPreference")
                .bind(categoryName).to("categoryName")
                .bind(categoryType).to("categoryType")
                .bind(amount).to("amount")
                .bind(txDate.toString()).to("txDate")
                .fetchAs(Boolean.class)
                .one();

        return result.orElse(false);
    }
}
