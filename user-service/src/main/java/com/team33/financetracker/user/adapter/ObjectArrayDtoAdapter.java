package com.team33.financetracker.user.adapter;

import java.util.Arrays;
import java.util.List;

public class ObjectArrayDtoAdapter {
    public List<Object> adapt(Object[] row) {
        return row == null ? List.of() : Arrays.asList(row);
    }
}
