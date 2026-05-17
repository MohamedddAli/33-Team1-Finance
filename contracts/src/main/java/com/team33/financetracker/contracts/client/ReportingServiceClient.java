package com.team33.financetracker.contracts.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "reporting-service", url = "${feign.reporting-service.url}")
public interface ReportingServiceClient {
    @GetMapping("/api/reports/user/{userId}/snapshot-count")
    Long getSnapshotCount(@PathVariable("userId") Long userId);
}
