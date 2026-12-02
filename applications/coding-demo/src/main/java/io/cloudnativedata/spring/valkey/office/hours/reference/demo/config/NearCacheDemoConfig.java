package io.cloudnativedata.spring.valkey.office.hours.reference.demo.config;

import lombok.extern.slf4j.Slf4j;

@Slf4j
//@Configuration
public class NearCacheDemoConfig {

    @org.springframework.beans.factory.annotation.Value("${readCount:10000}")
    private int readCount;

    @org.springframework.context.annotation.Bean
    org.springframework.boot.ApplicationRunner nearCache(io.cloudnativedata.spring.valkey.office.hours.repository.accounts.BankAccountNearCacheRepository repository) {

        return args -> {

            var account = nyla.solutions.core.patterns.creational.generator.JavaBeanGeneratorCreator.of(io.cloudnativedata.spring.valkey.office.hours.domain.account.BankAccount.class).create();
            repository.save(account);

            var actual = repository.findById(account.getId()).orElse(null);
            org.springframework.util.Assert.isTrue(account.equals(actual),"Matching");

            account.setAccountNumber(account.getAccountNumber() + 1);
            repository.save(account);

            Thread.sleep(50); //tracking is eventual consistent

            actual = repository.findById(account.getId()).orElse(null);

            log.info("Checking if equal account1:{} \n=\n account2:{}",account,actual);
            org.springframework.util.Assert.isTrue(account.equals(actual),"Matching");



            long startNanos = System.nanoTime();
            for (int i = 0; i < readCount; i++) {
                repository.findById(account.getId()).orElseThrow();
            }
            long totalNanos = System.nanoTime() - startNanos;

            double avgMicros = (totalNanos / (double) readCount) / 1_000.0;
            double avgMillis = avgMicros / 1_000.0;

            log.info("Reads: {}, Avg latency:  ({} ms)",
                    readCount,
                    String.format("%.4f", avgMillis));

        };

    }
}
