package io.cloudnativedata.spring.valkey.office.hours;

import io.cloudnativedata.spring.valkey.office.hours.domain.account.BankAccount;
import io.cloudnativedata.spring.valkey.office.hours.repository.accounts.BankAccountKeyValueRepository;
import io.cloudnativedata.spring.valkey.office.hours.repository.accounts.BankAccountNearCacheRepository;
import nyla.solutions.core.patterns.creational.generator.JavaBeanGeneratorCreator;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.Assert;

//@Configuration
public class NearCacheDemoConfig {

    @Bean
    ApplicationRunner nearCache(BankAccountNearCacheRepository repository, BankAccountKeyValueRepository valkeyRepository) {

        return args -> {

            var account = JavaBeanGeneratorCreator.of(BankAccount.class).create();
            valkeyRepository.save(account);

            var actual = repository.get(account.getId());
            Assert.isTrue(account.equals(actual),"Matching");

            account.setAccountNumber(account.getAccountNumber() + 1);
            valkeyRepository.save(account);

            actual = repository.get(account.getId());
            Assert.isTrue(account.equals(actual),"Matching");

            Assert.isTrue(account.equals(actual),"Matching");

        };

    }
}
