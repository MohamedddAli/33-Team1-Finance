package com.team33.financetracker.account.repository;

import com.team33.financetracker.account.model.AccountDocument;
import org.springframework.data.elasticsearch.repository.ElasticsearchRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface AccountSearchRepository extends ElasticsearchRepository<AccountDocument, String> {
}
