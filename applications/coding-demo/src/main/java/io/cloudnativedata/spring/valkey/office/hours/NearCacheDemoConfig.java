package io.cloudnativedata.spring.valkey.office.hours;

import io.cloudnativedata.spring.valkey.office.hours.domain.account.BankAccount;
import io.cloudnativedata.spring.valkey.office.hours.repository.accounts.BankAccountNearCacheRepository;
import lombok.extern.slf4j.Slf4j;
import nyla.solutions.core.patterns.creational.generator.JavaBeanGeneratorCreator;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.Assert;

@Slf4j
@Configuration
public class NearCacheDemoConfig {

    @Bean
    ApplicationRunner nearCache(BankAccountNearCacheRepository repository) {

        return args -> {

            var account = JavaBeanGeneratorCreator.of(BankAccount.class).create();
            repository.save(account);

            var actual = repository.findById(account.getId()).orElse(null);
            Assert.isTrue(account.equals(actual),"Matching");

            account.setAccountNumber(account.getAccountNumber() + 1);
            repository.save(account);

//            Thread.sleep(1000);

            actual = repository.findById(account.getId()).orElse(null);

            log.info("Checking if equal account1:{} \n=\n account2:{}",account,actual);
            Assert.isTrue(account.equals(actual),"Matching");


        };

    }
}
