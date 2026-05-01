package com.team33.financetracker.reporting.strategy;

import com.team33.financetracker.reporting.dto.RegenerateReportRequest;
import com.team33.financetracker.reporting.model.SavedReport;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class RegenerationStrategySelector {

    private final List<RegenerationStrategy> strategies;

    public RegenerationStrategySelector(List<RegenerationStrategy> strategies) {
        this.strategies = strategies;
    }

    public RegenerationStrategy select(SavedReport report, RegenerateReportRequest request) {
        for (RegenerationStrategy strategy : strategies) {
            if (strategy.supports(report, request)) {
                return strategy;
            }
        }

        return strategies.get(strategies.size() - 1);
    }
}