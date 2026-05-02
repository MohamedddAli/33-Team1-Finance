package com.team33.financetracker.transaction.service;

import org.springframework.data.neo4j.core.Neo4jClient;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Optional;

@Service
public class TransactionPatternService {

    private final Neo4jClient neo4jClient;

    public TransactionPatternService(Neo4jClient neo4jClient) {
        this.neo4jClient = neo4jClient;
    }

    public boolean recordSpendingPattern(Long transactionId, Long userId, String userName, String preferencesJson,
                                         String categoryName, String categoryType, Double amount, LocalDateTime txDate) {

        String currencyPreference = parseCurrencyPreference(preferencesJson);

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

    private String parseCurrencyPreference(String preferencesJson) {
        if (preferencesJson == null || preferencesJson.isBlank()) return "USD";
        try {
            int idx = preferencesJson.indexOf("\"currencyPreference\"");
            if (idx == -1) return "USD";
            int colon = preferencesJson.indexOf(':', idx);
            int start = preferencesJson.indexOf('"', colon + 1) + 1;
            int end = preferencesJson.indexOf('"', start);
            if (start > 0 && end > start) {
                return preferencesJson.substring(start, end);
            }
        } catch (Exception ignored) {}
        return "USD";
    }
}

