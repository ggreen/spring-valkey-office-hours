package io.cloudnativedata.spring.valkey.office.hours;

import com.github.benmanes.caffeine.cache.Cache;
import io.cloudnativedata.spring.valkey.office.hours.domain.account.BankAccount;
import io.cloudnativedata.spring.valkey.office.hours.repository.accounts.BankAccountKeyValueRepository;
import io.cloudnativedata.spring.valkey.office.hours.repository.accounts.BankAccountNearCacheRepository;
import io.cloudnativedata.spring.valkey.office.hours.serialization.JacksonCodec;
import io.lettuce.core.RedisChannelHandler;
import io.lettuce.core.RedisClient;
import io.lettuce.core.RedisConnectionStateListener;
import io.lettuce.core.TrackingArgs;
import io.lettuce.core.api.StatefulRedisConnection;
import io.lettuce.core.codec.StringCodec;
import io.lettuce.core.output.StatusOutput;
import io.lettuce.core.protocol.CommandArgs;
import io.lettuce.core.protocol.CommandType;
import io.lettuce.core.pubsub.RedisPubSubListener;
import io.lettuce.core.pubsub.StatefulRedisPubSubConnection;
import io.lettuce.core.pubsub.api.sync.RedisPubSubCommands;
import io.lettuce.core.support.caching.CacheAccessor;
import io.lettuce.core.support.caching.CacheFrontend;
import io.lettuce.core.support.caching.ClientSideCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.serializer.RedisSerializationContext.SerializationPair;
import org.springframework.data.redis.serializer.RedisSerializer;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;

@Configuration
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


    @Bean
    public LettuceConnectionFactory redisConnectionFactory() {
        return new LettuceConnectionFactory("localhost", 6379);
    }

    // Standard Spring Data Redis template for writes and non-tracked operations
    @Bean
    public StringRedisTemplate redisTemplate(RedisConnectionFactory factory) {
        return new StringRedisTemplate(factory);
    }

    // Near Cache frontend backed by Caffeine + Redis CLIENT TRACKING
    @Bean(destroyMethod = "close")
    public StatefulRedisPubSubConnection<String, String> nearCacheFrontend(
            LettuceConnectionFactory factory, JsonMapper jsonMapper,
            BankAccountNearCacheRepository repository) {
        // Extract the underlying Lettuce RedisClient managed by Spring
        RedisClient nativeClient = (RedisClient) factory.getRequiredNativeClient();

        // Establish a dedicated stateful connection for client tracking
        StatefulRedisPubSubConnection<String, String> subConn =
                nativeClient.connectPubSub();


        // Subscribe to invalidation channel
        RedisPubSubCommands<String, String> pubsub = subConn.sync();
        pubsub.subscribe("__redis__:invalidate");


        subConn.addListener(repository);

        // Enable tracking with redirect
        Long invClientId = subConn.sync().clientId();
        subConn.sync().dispatch(
                CommandType.CLIENT,
                new StatusOutput<>(StringCodec.UTF8),
                new CommandArgs<>(StringCodec.UTF8)
                        .add("TRACKING").add("ON")
                        .add("REDIRECT").add(invClientId));


        RedisClient client = RedisClient.create("redis://localhost:6379");
        StatefulRedisConnection<String, BankAccount> connection = client
                .connect(new JacksonCodec<BankAccount>(jsonMapper,BankAccount.class));

        ClientSideCaching.enable(
                (CacheAccessor<String, BankAccount>)repository,
                connection,
                TrackingArgs.Builder.enabled()
        );
        return subConn;
    }
}
