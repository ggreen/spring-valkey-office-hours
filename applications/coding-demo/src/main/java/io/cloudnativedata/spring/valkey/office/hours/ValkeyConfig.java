package io.cloudnativedata.spring.valkey.office.hours;

import com.github.benmanes.caffeine.cache.Cache;
import io.cloudnativedata.spring.valkey.office.hours.domain.account.BankAccount;
import io.cloudnativedata.spring.valkey.office.hours.repository.accounts.BankAccountNearCacheRepository;
import io.lettuce.core.ClientOptions;
import io.lettuce.core.RedisClient;
import io.lettuce.core.RedisURI;
import io.lettuce.core.TrackingArgs;
import io.lettuce.core.api.StatefulRedisConnection;
import io.lettuce.core.codec.StringCodec;
import io.lettuce.core.protocol.ProtocolVersion;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.serializer.RedisSerializationContext.SerializationPair;
import org.springframework.data.redis.serializer.RedisSerializer;

import java.time.Duration;
import java.util.List;

@Configuration
@Slf4j
public class ValkeyConfig {

    /** JSON values (readable with valkey-cli) and a TTL so stale entries age out. */
    @Bean
    RedisCacheConfiguration cacheConfiguration() {
        return RedisCacheConfiguration.defaultCacheConfig()
                .entryTtl(Duration.ofMinutes(5))
                .prefixCacheNameWith("catalog:")
                .serializeValuesWith(SerializationPair.fromSerializer(RedisSerializer.json()));
    }

    @Bean
    RedisSerializer<?> serializer(){
        return RedisSerializer.string();
    }



    @Bean(destroyMethod = "shutdown")
    RedisClient redisClient(@org.springframework.beans.factory.annotation.Value("${spring.data.redis.host:localhost}") String host,
                            @org.springframework.beans.factory.annotation.Value("${spring.data.redis.port:6379}") int port) {
        RedisClient client = RedisClient.create(RedisURI.create(host, port));
        // Push messages (invalidations) are only available on RESP3
        client.setOptions(ClientOptions.builder().protocolVersion(ProtocolVersion.RESP3).build());
        return client;
    }


    @Bean(name= "readConnection", destroyMethod = "close")
    StatefulRedisConnection<String, String> readConnection(RedisClient client){
        return client.connect(StringCodec.UTF8);
    }

    /** The connection that listens for invalidation push messages. */
//    @Bean(destroyMethod = "close")
    @Bean
    BankAccountNearCacheRepository trackingConnection(
            RedisClient client,
            @Value("${demo.tracking.bcast:true}") boolean bcast,
            @Value("${demo.tracking.prefix:product:}") String prefix,
            @Qualifier("writerConnection")
            StatefulRedisConnection<String, String> readConnection,
            @Qualifier("writerConnection")
            StatefulRedisConnection<String, String> writerConnection,
            Cache<String, BankAccount> cache) {


        var repository = new BankAccountNearCacheRepository(cache,
                readConnection,writerConnection);

        // Attach listener for RESP3 push frames (-> invalidate: ...)
        readConnection.addListener(message -> {
            if ("invalidate".equals(message.getType())) {
                // Content is [ "invalidate", [ key, ... ] ] (the keys list is null after FLUSHALL)
                List<Object> content = message.getContent(StringCodec.UTF8::decodeKey);
                if (content.size() > 1 && content.get(1) instanceof List<?> keys) {
                    keys.forEach(key -> repository.evict(String.valueOf(key)));
                } else {
                   log.info(">>> All keys invalidated (FLUSH)");
                }
            }
        });

        // BCAST: notified about every key under the prefix, even ones this client never read.
        // Default mode: only keys this connection has read (GET) are tracked, one notification each.
        TrackingArgs args = bcast
                ? TrackingArgs.Builder.enabled().bcast().prefixes(prefix)
                : TrackingArgs.Builder.enabled();
        readConnection.sync().clientTracking(args);

        return repository;
    }

    /** A separate connection plays the "other application" that updates data. */
    @Bean(name = "writerConnection", destroyMethod = "close")
    StatefulRedisConnection<String, String> writerConnection(RedisClient client) {
        return client.connect(StringCodec.UTF8);
    }


}
