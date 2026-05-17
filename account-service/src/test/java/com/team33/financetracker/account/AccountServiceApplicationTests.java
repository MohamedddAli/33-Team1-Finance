package com.team33.financetracker.account;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Disabled;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
        "spring.jpa.hibernate.ddl-auto=none",
        "spring.datasource.hikari.initialization-fail-timeout=0"
})
@Disabled("Requires Elasticsearch infrastructure; service-level tests cover logic without external containers")
class AccountServiceApplicationTests {

    @Test
    void contextLoads() {
    }

}
