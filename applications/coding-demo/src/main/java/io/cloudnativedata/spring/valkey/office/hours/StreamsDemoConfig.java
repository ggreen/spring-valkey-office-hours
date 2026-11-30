package io.cloudnativedata.spring.valkey.office.hours;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.connection.stream.MapRecord;
import org.springframework.data.redis.connection.stream.StreamOffset;
import org.springframework.data.redis.connection.stream.StreamRecords;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.serializer.RedisSerializer;
import org.springframework.data.redis.stream.StreamListener;
import org.springframework.data.redis.stream.StreamMessageListenerContainer;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;

//@Configuration
@Slf4j
public class StreamsDemoConfig {

    @Value("${productCount:500}")
    private int productCount;
    private final String productStream = "products";


    @Bean
    StreamMessageListenerContainer<String, MapRecord<String, String, String>> streamContainer(
            RedisConnectionFactory connectionFactory,
            RedisSerializer<String> serializer) {

        var containerOptions = StreamMessageListenerContainer.StreamMessageListenerContainerOptions
                .builder()
                .pollTimeout(Duration.ofMillis(100))
                .serializer(serializer)
                .errorHandler(t -> log.error("Stream error", t))
                .build();


        StreamListener<String, MapRecord<String, String, String>> streamListener1 =
         message -> {
            log.info("Consumer 1 Received MessageId: {}, Stream: {}, Body: {}", message.getId(),
                    message.getStream(),
                    message.getValue());
        };

        var container = StreamMessageListenerContainer.create(connectionFactory, containerOptions);
        container.receive(StreamOffset.fromStart(productStream), streamListener1);

        return container;
    }


    @Bean
    ApplicationRunner applicationRunner(StringRedisTemplate template)
    {
        return args -> {

            log.info("Waiting before publishing");
            Thread.sleep(5000);

            var record = StreamRecords.string(Map.of("hello","world "+ Instant.now()))
                    .withStreamKey(productStream);

            template.opsForStream().add(record);

            log.info("Published: " + record.getValue());

        };
    }

}
