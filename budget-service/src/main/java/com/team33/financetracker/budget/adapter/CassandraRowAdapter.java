package com.team33.financetracker.budget.adapter;

import com.datastax.oss.driver.api.core.cql.Row;

public class CassandraRowAdapter {
    public Row adapt(Row row) {
        return row;
    }
}
