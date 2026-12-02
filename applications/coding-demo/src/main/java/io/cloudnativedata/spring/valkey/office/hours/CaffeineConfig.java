package io.cloudnativedata.spring.valkey.office.hours;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import io.cloudnativedata.spring.valkey.office.hours.domain.account.BankAccount;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

@Configuration
@Slf4j
public class CaffeineConfig {

    @Bean
    Cache<String, BankAccount>  bankAccountCache(){
        // Configure bounded local L1 cache
       return Caffeine.newBuilder()
                .maximumSize(10_000)
                .expireAfterWrite(Duration.ofMinutes(10))
                .build();
    }
}
