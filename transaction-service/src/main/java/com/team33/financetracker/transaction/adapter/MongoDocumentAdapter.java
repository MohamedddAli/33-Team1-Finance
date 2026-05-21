package com.team33.financetracker.transaction.adapter;

import java.util.LinkedHashMap;
import java.util.Map;

import org.bson.Document;
import org.springframework.stereotype.Component;

@Component
public class MongoDocumentAdapter {

    public Map<String, Object> adapt(Document document) {
        return document == null ? new LinkedHashMap<>() : new LinkedHashMap<>(document);
    }
}
