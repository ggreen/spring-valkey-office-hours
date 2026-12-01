package io.cloudnativedata.spring.valkey.office.hours.repository.accounts;

import io.cloudnativedata.spring.valkey.office.hours.domain.account.BankAccount;
import org.springframework.data.keyvalue.repository.KeyValueRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface BankAccountKeyValueRepository extends KeyValueRepository<BankAccount, String> {
}
