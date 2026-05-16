package com.team33.financetracker.reporting.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.Map;

@FeignClient(
        name = "reporting-user-service-client",
        url = "${services.user-service.url}"
)
public interface UserServiceClient {

    @GetMapping("/api/users/{id}")
    Map<String, Object> getUserById(@PathVariable("id") Long id);

    @GetMapping("/api/users/{id}/profile")
    Map<String, Object> getUserProfile(@PathVariable("id") Long id);
}