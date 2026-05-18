package com.team33.financetracker.account;

import com.team33.financetracker.account.repository.AccountSearchRepository;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@SpringBootTest
class AccountServiceApplicationTests {

    @MockitoBean
    private AccountSearchRepository accountSearchRepository;

    @MockitoBean
    private ElasticsearchOperations elasticsearchOperations;

    @Test
    void contextLoads() {
    }

}
