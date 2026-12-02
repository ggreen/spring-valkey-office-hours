package io.cloudnativedata.spring.valkey.office.hours;


import org.springframework.context.annotation.Configuration;

//@Configuration
@lombok.extern.slf4j.Slf4j
public class PutGetDemoConfig {


    @org.springframework.context.annotation.Bean
    org.springframework.boot.ApplicationRunner putGetTemplate(org.springframework.data.redis.core.StringRedisTemplate template)
    {
        return args -> {
            var value = "Account:1";
            var key = "1";
            template.opsForValue().set(key, value);

            var actual = template.opsForValue().get(key);
            log.info("Received actual value: {}", actual);

            org.springframework.util.Assert.isTrue(value.equals(actual),"Expected found");
        };
    }


    @org.springframework.context.annotation.Bean
    org.springframework.boot.ApplicationRunner putGetRepository(io.cloudnativedata.spring.valkey.office.hours.repository.accounts.BankAccountKeyValueRepository repository)
    {
        return args -> {

            var bankAccount = nyla.solutions.core.patterns.creational.generator.JavaBeanGeneratorCreator.of(io.cloudnativedata.spring.valkey.office.hours.domain.account.BankAccount.class).create();
            repository.save(bankAccount);

            var found = repository.findById(bankAccount.getId()).orElse(null);
            log.info("Received Account:{}",found);


            org.springframework.util.Assert.isTrue(bankAccount.equals(found),"Bank account not found");

        };
    }
}
