package io.cloudnativedata.spring.valkey.office.hours;

import org.springframework.context.annotation.Configuration;

@Configuration
public class SpringAIConfig {

    @org.springframework.context.annotation.Bean
    org.springframework.data.redis.connection.jedis.JedisConnectionFactory factory(){
        return new org.springframework.data.redis.connection.jedis.JedisConnectionFactory();
    }

}
