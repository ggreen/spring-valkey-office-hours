package io.cloudnativedata.spring.valkey.office.hours;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.RedisSystemException;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.connection.stream.*;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.serializer.RedisSerializer;
import org.springframework.data.redis.stream.StreamListener;
import org.springframework.data.redis.stream.StreamMessageListenerContainer;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

//@Configuration
@Slf4j
public class StreamsGroupDemoConfig {

    @Value("${productCount:500}")
    private int productCount;
    private final String productStream = "products";
    private final static String groupName = "my-consumer-group";


    @Bean
    StreamMessageListenerContainer<String, MapRecord<String, String, String>> streamContainer(
            RedisConnectionFactory connectionFactory,
            RedisSerializer<String> serializer,
            StringRedisTemplate redisTemplate) {



        // 1. Ensure the stream and consumer group exist before starting the container
        try {
            redisTemplate.opsForStream().createGroup(productStream, ReadOffset.from("0-0"), groupName);
        }catch (RedisSystemException e) {
            // Ignore BUSYGROUP error if the group already exists
            if (e.getRootCause() == null || !e.getRootCause().getMessage().contains("BUSYGROUP")) {
                throw e;
            }
        }

        var containerOptions = StreamMessageListenerContainer.StreamMessageListenerContainerOptions
                .builder()
                .pollTimeout(Duration.ofMillis(100))
                .serializer(serializer)
                .errorHandler(t -> log.error("Stream error", t))
                .build();


        //reset offset
        redisTemplate.execute((RedisCallback<Object>) connection ->
                connection.execute(
                        "XGROUP",
                        "SETID".getBytes(StandardCharsets.UTF_8),
                        productStream.getBytes(StandardCharsets.UTF_8),
                        groupName.getBytes(StandardCharsets.UTF_8),
                        "0-0".getBytes(StandardCharsets.UTF_8)
                )
        );


        StreamListener<String, MapRecord<String, String, String>> streamListener1 =
                message -> log.info("Consumer 1 Received MessageId: {}, Stream: {}, Body: {}",
                        message.getId(),
                        message.getStream(),
                        message.getValue());

        StreamListener<String, MapRecord<String, String, String>> streamListener2 =
                message -> log.info("Consumer 2 Received MessageId: {}, Stream: {}, Body: {}",
                        message.getId(),
                        message.getStream(),
                        message.getValue());

        var container = StreamMessageListenerContainer.create(connectionFactory, containerOptions);

        // 2. Register Consumer 1 (using receiveAutoAck to automatically XACK on success)
        container.receiveAutoAck(
                Consumer.from(groupName, "consumer-1"),
                StreamOffset.create(productStream, ReadOffset.lastConsumed()),
                streamListener1
        );

        // 3. Register Consumer 2 in the same group
        container.receiveAutoAck(
                Consumer.from(groupName, "consumer-2"),
                StreamOffset.create(productStream, ReadOffset.lastConsumed()),
                streamListener2
        );

        return container;
    }


//    @Bean
    ApplicationRunner streamGroupRunner(StringRedisTemplate template)
    {
        return args -> {

            log.info("Waiting before publishing");
            Thread.sleep(1000);


            List<String> options = List.of("Apple", "Banana", "Cherry");


            for (int i = 0; i < productCount; i++) {

                var key = options.get(ThreadLocalRandom.current().nextInt(options.size()));
                var record = StreamRecords.string(Map.of(key,key+ Instant.now()))
                        .withStreamKey(productStream);

                template.opsForStream().add(record);

                log.info("Published: " + record.getValue());
            }



        };
    }
}
