package com.team33.financetracker.budget.client;

import com.team33.financetracker.budget.dto.UserDTO;
import java.util.List;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

@FeignClient(name = "user-service", url = "${feign.user-service.url}")
public interface UserServiceClient {

    @GetMapping("/api/users/{id}")
    UserDTO getUser(@PathVariable("id") Long id);

    @GetMapping("/api/users/by-ids")
    List<UserDTO> getUsersByIds(@RequestParam("ids") List<Long> ids);
}
