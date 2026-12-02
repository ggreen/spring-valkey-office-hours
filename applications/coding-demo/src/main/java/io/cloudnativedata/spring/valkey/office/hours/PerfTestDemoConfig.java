package io.cloudnativedata.spring.valkey.office.hours;


import org.springframework.context.annotation.Configuration;

//@Configuration
@lombok.extern.slf4j.Slf4j
public class PerfTestDemoConfig {

    @org.springframework.beans.factory.annotation.Value("${recordCount:10000}")
    private int recordCount;
    private final String streamName = "products";

    @org.springframework.context.annotation.Bean
    java.util.Collection<io.cloudnativedata.spring.valkey.office.hours.repository.accounts.entity.BankAccountEntity> bankAccountEntities(java.util.Collection<io.cloudnativedata.spring.valkey.office.hours.domain.account.BankAccount> bankAccount)
    {
        return bankAccount.stream().map(acct -> io.cloudnativedata.spring.valkey.office.hours.repository.accounts.entity.BankAccountEntity
                .builder()
                .bankAccountId(acct.getId())
                .bankAccount(acct)
                .build()).toList();
    }

    @org.springframework.context.annotation.Bean
    java.util.Collection<io.cloudnativedata.spring.valkey.office.hours.domain.account.BankAccount> bankAccount()
    {
        return nyla.solutions.core.patterns.creational.generator.JavaBeanGeneratorCreator.of(io.cloudnativedata.spring.valkey.office.hours.domain.account.BankAccount.class).createCollection(recordCount);
    }

    @org.springframework.context.annotation.Bean
    org.springframework.boot.ApplicationRunner oracleComparisonThroughput(io.cloudnativedata.spring.valkey.office.hours.repository.accounts.BankAccountJpaRepository jpaRepository,
                                                                          io.cloudnativedata.spring.valkey.office.hours.repository.accounts.BankAccountKeyValueRepository valkeyRepository,
                                                 java.util.Collection<io.cloudnativedata.spring.valkey.office.hours.domain.account.BankAccount> bankAccounts,
                                                 java.util.Collection<io.cloudnativedata.spring.valkey.office.hours.repository.accounts.entity.BankAccountEntity> bankAccountEntities) {
        return args -> {

            var bankAccount = nyla.solutions.core.patterns.creational.generator.JavaBeanGeneratorCreator.of(io.cloudnativedata.spring.valkey.office.hours.domain.account.BankAccount.class).create();
            var bankAccountEntity = nyla.solutions.core.patterns.creational.generator.JavaBeanGeneratorCreator.of(io.cloudnativedata.spring.valkey.office.hours.repository.accounts.entity.BankAccountEntity.class).create();

            var warmupIterations = 1_000;
            var measuredIterations = 1_000;

            // 1. Warm up JVM (C2 JIT), Netty/Lettuce buffers, and HikariCP connections
            for (int i = 0; i < warmupIterations; i++) {
                valkeyRepository.save(bankAccount);
                valkeyRepository.findById(bankAccount.getId()).orElseThrow();
                jpaRepository.save(bankAccountEntity);
                jpaRepository.findById(bankAccountEntity.getBankAccountId()).orElseThrow();
            }


            log.info("Starting Oracle throughput benchmark count: {}", recordCount);

            long start = System.nanoTime();
            for (var record : bankAccountEntities)
                jpaRepository.save(record);
            long end = System.nanoTime();

            double elapsedSeconds = (end - start) / 1_000_000_000.0;
            double oracleWritesPerSecond = bankAccountEntities.size() / elapsedSeconds;

            log.info("Oracle Writes per second: {}", String.format("%.2f", oracleWritesPerSecond));

            log.info("Starting Valkey throughput benchmark count: {}", recordCount);

            start = System.nanoTime();
            for (var record : bankAccounts)
                valkeyRepository.save(record);
            end = System.nanoTime();

            elapsedSeconds = (end - start) / 1_000_000_000.0;
            var valkeyWritesPerSecond = bankAccounts.size() / elapsedSeconds;

            log.info("Valkey Writes per second: {}", String.format("%.2f", valkeyWritesPerSecond));


            double percentImprovement = ((valkeyWritesPerSecond - oracleWritesPerSecond) / oracleWritesPerSecond) * 100.0;
            double speedupMultiplier = valkeyWritesPerSecond / oracleWritesPerSecond;

            log.info("Improvement - Valkey is: {}% ({}x faster)",
                    String.format("%.2f", percentImprovement),
                    String.format("%.2f", speedupMultiplier));



            start = System.nanoTime();
            for (var record : bankAccounts) {
                valkeyRepository.findById(record.getId());
            }
            end = System.nanoTime();


            long totalNs = end - start;
            int iterations = bankAccounts.size();
            double valkeyAvgLatencyMs = (totalNs / (double) iterations) / 1_000_000.0;
            double valkeyAvgLatencyUs = (totalNs / (double) iterations) / 1_000.0;

            log.info("Valkey Average latency: {} ms ({} µs)",
                    String.format("%.4f", valkeyAvgLatencyMs),
                    String.format("%.2f", valkeyAvgLatencyUs));


            start = System.nanoTime();
            for (var record : bankAccountEntities) {
                jpaRepository.findById(record.getBankAccountId());
            }
             end = System.nanoTime();

            totalNs = end - start;
            var oracleAvgLatencyMs = (totalNs / (double) iterations) / 1_000_000.0;
            var oracleAvgLatencyUs = (totalNs / (double) iterations) / 1_000.0;

            log.info("Oracle Average latency: {} ms ({} µs)",
                    String.format("%.4f", oracleAvgLatencyMs),
                    String.format("%.2f", oracleAvgLatencyUs));


            double speedup = oracleAvgLatencyMs / valkeyAvgLatencyMs;
            double percentFaster = ((oracleAvgLatencyMs - valkeyAvgLatencyMs) / oracleAvgLatencyMs) * 100.0;
            double savedUs = oracleAvgLatencyUs - valkeyAvgLatencyUs;

            log.info("Valkey is {}x faster ({}% latency reduction, saving {} µs per call)",
                    String.format("%.2f", speedup),
                    String.format("%.1f", percentFaster),
                    String.format("%.2f", savedUs));

        };
    }

}
