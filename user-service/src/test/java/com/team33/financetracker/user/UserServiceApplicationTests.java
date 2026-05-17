package com.team33.financetracker.user;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Disabled;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
        "spring.jpa.hibernate.ddl-auto=none",
        "spring.datasource.hikari.initialization-fail-timeout=0"
})
@Disabled("Requires external infrastructure; messaging/service unit tests cover local behavior")
class UserServiceApplicationTests {

    @Test
    void contextLoads() {
    }

}
