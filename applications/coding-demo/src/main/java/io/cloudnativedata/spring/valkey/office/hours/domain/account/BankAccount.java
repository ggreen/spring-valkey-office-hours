package io.cloudnativedata.spring.valkey.office.hours.domain.account;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class BankAccount {
    private String id;             // Internal UUID or core banking ID
    private String accountNumber;   // e.g., "****4829"
    private String customerId;            // Owner CID
    private String transitNumber;         // 5-digit Canadian branch transit (e.g., "00002")
    private String countryCode;           // ISO-3166 (e.g., "CA", "MX", "PE", "CL")
    private AccountType accountType;
    private AccountStatus status;
    private BigDecimal ledgerBalance;     // Settled balance
    private BigDecimal availableBalance;  // Ledger minus pending holds + overdraft
    private Instant updatedAt;
}
