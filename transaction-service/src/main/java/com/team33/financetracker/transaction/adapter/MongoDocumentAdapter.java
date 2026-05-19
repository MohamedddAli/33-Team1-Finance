package com.team33.financetracker.transaction.adapter;

import org.bson.Document;

import java.util.Map;

public class MongoDocumentAdapter {
    public Document toDocument(Map<String, Object> values) {
        return values == null ? new Document() : new Document(values);
    }
}
