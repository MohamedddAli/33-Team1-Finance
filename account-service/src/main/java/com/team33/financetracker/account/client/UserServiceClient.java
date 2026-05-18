package com.team33.financetracker.account.client;

import com.team33.financetracker.account.client.dto.UserDTO;
import com.team33.financetracker.account.exception.RemoteResourceNotFoundException;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "user-service", url = "${feign.user-service.url}")
public interface UserServiceClient {

    @GetMapping("/api/users/{id}")
    UserDTO getUser(@PathVariable("id") Long id) throws RemoteResourceNotFoundException;
}
