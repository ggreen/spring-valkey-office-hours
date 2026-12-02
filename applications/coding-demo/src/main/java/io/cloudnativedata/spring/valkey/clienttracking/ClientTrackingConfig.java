package io.cloudnativedata.spring.valkey.clienttracking;

import io.lettuce.core.ClientOptions;
import io.lettuce.core.RedisClient;
import io.lettuce.core.RedisURI;
import io.lettuce.core.TrackingArgs;
import io.lettuce.core.api.StatefulRedisConnection;
import io.lettuce.core.codec.StringCodec;
import io.lettuce.core.protocol.ProtocolVersion;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
@Slf4j
public class ClientTrackingConfig {

    @Bean(destroyMethod = "shutdown")
    RedisClient redisClient(@Value("${spring.data.redis.host:localhost}") String host,
                            @Value("${spring.data.redis.port:6379}") int port) {
        RedisClient client = RedisClient.create(RedisURI.create(host, port));
        // Push messages (invalidations) are only available on RESP3
        client.setOptions(ClientOptions.builder().protocolVersion(ProtocolVersion.RESP3).build());
        return client;
    }

    /** The connection that listens for invalidation push messages. */
    @Bean(destroyMethod = "close")
    StatefulRedisConnection<String, String> trackingConnection(
            RedisClient client,
            @Value("${demo.tracking.bcast:true}") boolean bcast,
            @Value("${demo.tracking.prefix:product:}") String prefix) {

        StatefulRedisConnection<String, String> connection = client.connect(StringCodec.UTF8);

        // Attach listener for RESP3 push frames (-> invalidate: ...)
        connection.addListener(message -> {
            if ("invalidate".equals(message.getType())) {
                // Content is [ "invalidate", [ key, ... ] ] (the keys list is null after FLUSHALL)
                List<Object> content = message.getContent(StringCodec.UTF8::decodeKey);
                if (content.size() > 1 && content.get(1) instanceof List<?> keys) {
                    keys.forEach(key -> log.info(">>> Received Key updated: {}" ,key));
                } else {
                    log.info(">>> Received All keys invalidated (FLUSH)");
                }
            }
        });

        // BCAST: notified about every key under the prefix, even ones this client never read.
        // Default mode: only keys this connection has read (GET) are tracked, one notification each.
        TrackingArgs args = bcast
                ? TrackingArgs.Builder.enabled().bcast().prefixes(prefix)
                : TrackingArgs.Builder.enabled();
        connection.sync().clientTracking(args);
        return connection;
    }

    /** A separate connection plays the "other application" that updates data. */
    @Bean(destroyMethod = "close")
    StatefulRedisConnection<String, String> writerConnection(RedisClient client) {
        return client.connect(StringCodec.UTF8);
    }
}
