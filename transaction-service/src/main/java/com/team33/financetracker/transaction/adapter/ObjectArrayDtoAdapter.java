package com.team33.financetracker.transaction.adapter;

import java.util.Arrays;
import java.util.List;

import org.springframework.stereotype.Component;

@Component
public class ObjectArrayDtoAdapter {

    public List<Object> adapt(Object[] row) {
        return row == null ? List.of() : Arrays.asList(row);
    }
}
