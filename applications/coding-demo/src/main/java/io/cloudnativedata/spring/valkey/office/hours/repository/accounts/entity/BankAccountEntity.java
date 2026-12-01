package io.cloudnativedata.spring.valkey.office.hours.repository.accounts.entity;

import io.cloudnativedata.spring.valkey.office.hours.domain.account.BankAccount;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class BankAccountEntity {
    @Id
    private String bankAccountId;

    @Embedded
    private BankAccount bankAccount;
}
