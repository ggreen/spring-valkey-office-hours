package io.cloudnativedata.spring.valkey.office.hours;

import io.cloudnativedata.spring.valkey.office.hours.properties.ValkeyCacheProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.serializer.RedisSerializationContext.SerializationPair;
import org.springframework.data.redis.serializer.RedisSerializer;

@Configuration
@EnableConfigurationProperties(ValkeyCacheProperties.class)
public class ValkeyConfig {


    /** JSON values (readable with valkey-cli) and a TTL so stale entries age out. */
    @Bean
    RedisCacheConfiguration cacheConfiguration(ValkeyCacheProperties cacheProperties) {
        return RedisCacheConfiguration.defaultCacheConfig()
                .entryTtl(cacheProperties.entryTtl())
                .prefixCacheNameWith(cacheProperties.prefix())
                .serializeValuesWith(SerializationPair.fromSerializer(RedisSerializer.json()));
    }
}
