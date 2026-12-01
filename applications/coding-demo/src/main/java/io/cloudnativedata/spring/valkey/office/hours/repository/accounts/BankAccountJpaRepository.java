package io.cloudnativedata.spring.valkey.office.hours.repository.accounts;

import io.cloudnativedata.spring.valkey.office.hours.repository.accounts.entity.BankAccountEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface BankAccountJpaRepository extends JpaRepository<BankAccountEntity, String> {
}
