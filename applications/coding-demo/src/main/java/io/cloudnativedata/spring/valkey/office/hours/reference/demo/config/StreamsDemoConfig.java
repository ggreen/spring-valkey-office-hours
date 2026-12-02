package io.cloudnativedata.spring.valkey.office.hours.reference.demo.config;



//@org.springframework.context.annotation.Configuration
@lombok.extern.slf4j.Slf4j
public class StreamsDemoConfig {

    @org.springframework.beans.factory.annotation.Value("${productCount:500}")
    private int productCount;
    private final String productStream = "products";


    @org.springframework.context.annotation.Bean
    org.springframework.data.redis.stream.StreamMessageListenerContainer<String, org.springframework.data.redis.connection.stream.MapRecord<String, String, String>> streamContainer(
            org.springframework.data.redis.connection.RedisConnectionFactory connectionFactory,
            org.springframework.data.redis.serializer.RedisSerializer<String> serializer) {

        var containerOptions = org.springframework.data.redis.stream.StreamMessageListenerContainer.StreamMessageListenerContainerOptions
                .builder()
                .pollTimeout(java.time.Duration.ofMillis(100))
                .serializer(serializer)
                .errorHandler(t -> log.error("Stream error", t))
                .build();


        org.springframework.data.redis.stream.StreamListener<String, org.springframework.data.redis.connection.stream.MapRecord<String, String, String>> streamListener1 =
         message -> {
            log.info("Consumer 1 Received MessageId: {}, Stream: {}, Body: {}", message.getId(),
                    message.getStream(),
                    message.getValue());
        };

        var container = org.springframework.data.redis.stream.StreamMessageListenerContainer.create(connectionFactory, containerOptions);
        container.receive(org.springframework.data.redis.connection.stream.StreamOffset
                .fromStart(productStream), streamListener1);

        return container;
    }


//    @org.springframework.context.annotation.Bean
    org.springframework.boot.ApplicationRunner applicationRunner(org.springframework.data.redis.core.StringRedisTemplate template)
    {
        return args -> {

            log.info("Waiting before publishing");
            Thread.sleep(5000);

            var record = org.springframework.data.redis.connection.stream.StreamRecords.string(
                    java.util.Map.of("hello","world "+ java.time.Instant.now()))
                    .withStreamKey(productStream);

            template.opsForStream().add(record);

            log.info("Published: " + record.getValue());

        };
    }

}
