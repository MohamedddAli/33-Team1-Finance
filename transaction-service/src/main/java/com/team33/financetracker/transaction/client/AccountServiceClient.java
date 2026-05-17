package com.team33.financetracker.transaction.client;

import com.team33.financetracker.transaction.dto.AccountDTO;
import com.team33.financetracker.transaction.dto.AccountsExistDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@FeignClient(name = "account-service", url = "${feign.account-service.url}")
public interface AccountServiceClient {

    @GetMapping("/api/accounts/exists")
    AccountsExistDTO accountsExist(@RequestParam("ids") List<Long> ids);

    @GetMapping("/api/accounts/{id}")
    AccountDTO getAccount(@PathVariable("id") Long id);
}
