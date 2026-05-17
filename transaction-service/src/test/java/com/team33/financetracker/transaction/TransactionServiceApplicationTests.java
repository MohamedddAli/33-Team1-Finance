package com.team33.financetracker.transaction;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Disabled;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
        "spring.jpa.hibernate.ddl-auto=none",
        "spring.datasource.hikari.initialization-fail-timeout=0"
})
@Disabled("Requires external PostgreSQL/Neo4j/RabbitMQ infrastructure; service and saga unit tests cover local behavior")
class TransactionServiceApplicationTests {

    @Test
    void contextLoads() {
    }

}
