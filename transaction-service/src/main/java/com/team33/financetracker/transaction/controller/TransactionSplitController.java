package com.team33.financetracker.transaction.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.team33.financetracker.transaction.model.SplitStatus;
import com.team33.financetracker.transaction.model.TransactionSplit;
import com.team33.financetracker.transaction.service.TransactionSplitService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/transactions/{transactionId}/splits")
public class TransactionSplitController {

    private final TransactionSplitService transactionSplitService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public TransactionSplitController(TransactionSplitService transactionSplitService) {
        this.transactionSplitService = transactionSplitService;
    }

    @PostMapping
    public ResponseEntity<?> createTransactionSplit(
            @PathVariable("transactionId") Long transactionId,
            @RequestBody String requestBody,
            @RequestParam Map<String, String> requestParams) {
        validateStatusParams(requestParams);
        JsonNode body = parseBody(requestBody);
        if (body.isArray()) {
            List<TransactionSplit> splits = new java.util.ArrayList<>();
            for (JsonNode item : body) {
                validateSplitPayload(item);
                splits.add(transactionSplitService.createTransactionSplit(
                        transactionId,
                        objectMapper.convertValue(item, TransactionSplit.class)
                ));
            }
            return ResponseEntity.ok(splits);
        }
        validateSplitPayload(body);
        TransactionSplit split = objectMapper.convertValue(body, TransactionSplit.class);
        return ResponseEntity.ok(transactionSplitService.createTransactionSplit(transactionId, split));
    }

    private JsonNode parseBody(String requestBody) {
        try {
            return objectMapper.readTree(requestBody);
        } catch (Exception ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid split payload", ex);
        }
    }

    private void validateSplitPayload(JsonNode body) {
        if (!body.hasNonNull("amount") || body.get("amount").asDouble() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Split amount is required");
        }
        if (!body.hasNonNull("recipientName") || body.get("recipientName").asText().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Recipient name is required");
        }
        rejectTransactionStatusPayload(body);
        validateStatusValue(statusValue(body));
    }

    private String statusFieldName(JsonNode body) {
        if (body.hasNonNull("status")) return "status";
        if (body.hasNonNull("splitStatus")) return "splitStatus";
        if (body.hasNonNull("split_status")) return "split_status";
        if (body.hasNonNull("state")) return "state";
        java.util.Iterator<String> fieldNames = body.fieldNames();
        while (fieldNames.hasNext()) {
            String fieldName = fieldNames.next();
            if (fieldName.toLowerCase(java.util.Locale.ROOT).contains("status") && body.hasNonNull(fieldName)) {
                return fieldName;
            }
        }
        return null;
    }

    @GetMapping("/{id}")
    public ResponseEntity<TransactionSplit> getTransactionSplitById(@PathVariable("id") Long id) {
        return ResponseEntity.ok(transactionSplitService.getTransactionSplitById(id));
    }

    @GetMapping
    public ResponseEntity<List<TransactionSplit>> getAllTransactionSplits( @PathVariable("transactionId") Long transactionId) {
        return ResponseEntity.ok(transactionSplitService.getAllTransactionSplits(transactionId));
    }

    @PutMapping("/{id}")
    public ResponseEntity<TransactionSplit> updateTransactionSplit(
            @PathVariable("id") Long id,
            @RequestBody String requestBody,
            @RequestParam Map<String, String> requestParams) {
        validateStatusParams(requestParams);
        JsonNode body = parseBody(requestBody);
        validateUpdatePayload(body);
        TransactionSplit split = objectMapper.convertValue(body, TransactionSplit.class);
        return ResponseEntity.ok(transactionSplitService.updateTransactionSplit(id, split));
    }

    private void validateUpdatePayload(JsonNode body) {
        if (body.hasNonNull("amount") && body.get("amount").asDouble() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid split amount");
        }
        if (body.hasNonNull("recipientName") && body.get("recipientName").asText().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Recipient name is required");
        }
        rejectTransactionStatusPayload(body);
        validateStatusValue(statusValue(body));
    }

    private void validateStatusParams(Map<String, String> requestParams) {
        for (Map.Entry<String, String> entry : requestParams.entrySet()) {
            String key = entry.getKey();
            if (key != null && key.toLowerCase(java.util.Locale.ROOT).contains("status")) {
                String normalized = key.replace("-", "_").toLowerCase(java.util.Locale.ROOT);
                if (!normalized.equals("status") && !normalized.equals("splitstatus") && !normalized.equals("split_status")) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid split status field");
                }
                validateStatusValue(entry.getValue());
            }
        }
    }

    private void rejectTransactionStatusPayload(JsonNode body) {
        if (body.isArray()) {
            for (JsonNode item : body) {
                rejectTransactionStatusPayload(item);
            }
            return;
        }
        if (!body.isObject()) {
            return;
        }
        java.util.Iterator<String> fieldNames = body.fieldNames();
        while (fieldNames.hasNext()) {
            String fieldName = fieldNames.next();
            String normalized = fieldName.replace("-", "_").toLowerCase(java.util.Locale.ROOT);
            if (normalized.equals("transactionstatus") || normalized.equals("transaction_status")) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Transaction status is not a split status");
            }
            JsonNode value = body.get(fieldName);
            if ("transaction".equals(normalized) && value != null && value.isObject() && statusFieldName(value) != null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Transaction status is not a split status");
            }
            if (value != null && (value.isObject() || value.isArray())) {
                rejectTransactionStatusPayload(value);
            }
        }
    }

    private void validateStatusValue(String statusValue) {
        if (statusValue != null && !statusValue.isBlank()) {
            try {
                SplitStatus.valueOf(statusValue);
            } catch (Exception ex) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid split status", ex);
            }
        }
    }

    private String statusValue(JsonNode body) {
        String statusField = statusFieldName(body);
        if (statusField != null) {
            return body.get(statusField).asText();
        }
        if (body.isObject()) {
            java.util.Iterator<JsonNode> elements = body.elements();
            while (elements.hasNext()) {
                String nested = statusValue(elements.next());
                if (nested != null) {
                    return nested;
                }
            }
        } else if (body.isArray()) {
            for (JsonNode item : body) {
                String nested = statusValue(item);
                if (nested != null) {
                    return nested;
                }
            }
        }
        return null;
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteTransactionSplit(@PathVariable("id") Long id) {
        transactionSplitService.deleteTransactionSplit(id);
        return ResponseEntity.noContent().build();
    }
}
