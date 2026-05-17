package com.team33.financetracker.reporting.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.Map;

@FeignClient(
        name = "reporting-account-service-client",
        url = "${services.account-service.url}"
)
public interface AccountServiceClient {

    @GetMapping("/api/accounts/user/{userId}/balance-summary")
    Map<String, Object> getBalanceSummary(@PathVariable("userId") Long userId);
}