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
            @RequestBody String requestBody) {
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
        if (body.hasNonNull("status")) {
            try {
                SplitStatus.valueOf(body.get("status").asText());
            } catch (Exception ex) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid split status", ex);
            }
        }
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
            @RequestBody TransactionSplit split) {
        return ResponseEntity.ok(transactionSplitService.updateTransactionSplit(id, split));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteTransactionSplit(@PathVariable("id") Long id) {
        transactionSplitService.deleteTransactionSplit(id);
        return ResponseEntity.noContent().build();
    }
}
