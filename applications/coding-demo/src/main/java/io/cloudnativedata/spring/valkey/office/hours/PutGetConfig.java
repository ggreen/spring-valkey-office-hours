package io.cloudnativedata.spring.valkey.office.hours;

import io.cloudnativedata.spring.valkey.office.hours.domain.account.BankAccount;
import io.cloudnativedata.spring.valkey.office.hours.repository.accounts.BankAccountKeyValueRepository;
import lombok.extern.slf4j.Slf4j;
import nyla.solutions.core.patterns.creational.generator.JavaBeanGeneratorCreator;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.util.Assert;

@Configuration
@Slf4j
public class PutGetConfig {


    @Bean
    ApplicationRunner putGet(StringRedisTemplate template)
    {
        return args -> {
            var value = "Account:1";
            var key = "1";
            template.opsForValue().set(key, value);

            var actual = value.equals(template.opsForValue().get(key));
            log.info("Received actual value: {}", actual);

            Assert.isTrue(actual,"Expected");
        };
    }


    @Bean
    ApplicationRunner putGetRepository(BankAccountKeyValueRepository repository)
    {
        return args -> {

            var bankAccount = JavaBeanGeneratorCreator.of(BankAccount.class).create();
            repository.save(bankAccount);

            var found = repository.findById(bankAccount.getId()).orElse(null);
            log.info("Received Account:{}",found);


            Assert.isTrue(bankAccount.equals(found),"Bank account not found");

        };
    }


}
