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
                "MERGE (u:User:UserNode {userId: $userId}) " +
                "SET u.id = $userId, u.user_id = $userId, u.name = $userName, u.currencyPreference = $currencyPreference " +
                "MERGE (c:Category:CategoryNode {name: $categoryName}) " +
                "SET c.categoryName = $categoryName, c.category = $categoryName, " +
                "    c.categoryType = $categoryType, c.type = $categoryType, c.categoryTypeLegacy = $categoryType " +
                "MERGE (u)-[r:SPENT_ON]->(c) " +
                "WITH r, $transactionId AS txId, $amount AS amount, $txDate AS txDate, " +
                "     coalesce(r.recorded_transaction_ids, []) AS recordedIds " +
                "WITH r, txId, amount, txDate, recordedIds, " +
                "     CASE WHEN r.recorded_transaction_ids IS NULL THEN true " +
                "          WHEN NOT txId IN recordedIds THEN true " +
                "          ELSE false END AS isNewTx " +
                "SET r.transactionCount = coalesce(r.transactionCount, 0) + (CASE WHEN isNewTx THEN 1 ELSE 0 END), " +
                "    r.transaction_count = coalesce(r.transaction_count, 0) + (CASE WHEN isNewTx THEN 1 ELSE 0 END), " +
                "    r.totalAmount = coalesce(r.totalAmount, 0.0) + (CASE WHEN isNewTx THEN amount ELSE 0.0 END), " +
                "    r.total_amount = coalesce(r.total_amount, 0.0) + (CASE WHEN isNewTx THEN amount ELSE 0.0 END), " +
                "    r.lastTransactionDate = CASE WHEN isNewTx THEN txDate ELSE r.lastTransactionDate END, " +
                "    r.last_transaction_date = CASE WHEN isNewTx THEN txDate ELSE r.last_transaction_date END, " +
                "    r.recorded_transaction_ids = coalesce(r.recorded_transaction_ids, []) + (CASE WHEN isNewTx THEN [txId] ELSE [] END) " +
                "WITH r, isNewTx " +
                "MATCH (u:UserNode {userId: $userId}) " +
                "MATCH (c:CategoryNode {name: $categoryName}) " +
                "MERGE (u)-[h:HAS_SPENDING_PATTERN]->(c) " +
                "SET h.transactionCount = r.transactionCount, h.transaction_count = r.transaction_count, " +
                "    h.totalAmount = r.totalAmount, h.total_amount = r.total_amount, " +
                "    h.lastTransactionDate = r.lastTransactionDate, h.last_transaction_date = r.last_transaction_date, " +
                "    h.recorded_transaction_ids = r.recorded_transaction_ids " +
                "RETURN isNewTx";

        Optional<Boolean> result = neo4jClient.query(cypher)
                .bind(transactionId).to("transactionId")
                .bind(userId).to("userId")
                .bind(userName == null ? "Unknown" : userName).to("userName")
                .bind(currencyPreference).to("currencyPreference")
                .bind(categoryName).to("categoryName")
                .bind(categoryType).to("categoryType")
                .bind(amount).to("amount")
                .bind(txDate).to("txDate")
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
