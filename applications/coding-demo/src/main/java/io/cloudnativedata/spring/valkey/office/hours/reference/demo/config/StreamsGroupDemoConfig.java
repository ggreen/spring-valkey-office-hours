package io.cloudnativedata.spring.valkey.office.hours.reference.demo.config;

//@org.springframework.context.annotation.Configuration
@lombok.extern.slf4j.Slf4j
public class StreamsGroupDemoConfig {

    @org.springframework.beans.factory.annotation.Value("${productCount:500}")
    private int productCount;
    private final String productStream = "products";
    private final static String groupName = "my-consumer-group";


    @org.springframework.context.annotation.Bean
    org.springframework.data.redis.stream.StreamMessageListenerContainer<String, org.springframework.data.redis.connection.stream.MapRecord<String, String, String>> streamContainer(
            org.springframework.data.redis.connection.RedisConnectionFactory connectionFactory,
            org.springframework.data.redis.serializer.RedisSerializer<String> serializer,
            org.springframework.data.redis.core.StringRedisTemplate redisTemplate) {



        // 1. Ensure the stream and consumer group exist before starting the container
        try {
            redisTemplate.opsForStream().createGroup(productStream, org.springframework.data.redis.connection.stream.ReadOffset.from("0-0"), groupName);
        }catch (java.lang.RuntimeException e) {
            // Ignore BUSYGROUP error if the group already exists
            if (!e.getMessage().contains("BUSYGROUP")) {
                throw e;
            }
        }

        var containerOptions = org.springframework.data.redis.stream.StreamMessageListenerContainer.StreamMessageListenerContainerOptions
                .builder()
                .pollTimeout( java.time.Duration.ofMillis(100))
                .serializer(serializer)
                .errorHandler(t -> log.error("Stream error", t))
                .build();


        //reset offset
        redisTemplate.execute((org.springframework.data.redis.core.RedisCallback<Object>) connection ->
                connection.execute(
                        "XGROUP",
                        "SETID".getBytes(java.nio.charset.StandardCharsets.UTF_8),
                        productStream.getBytes(java.nio.charset.StandardCharsets.UTF_8),
                        groupName.getBytes(java.nio.charset.StandardCharsets.UTF_8),
                        "0-0".getBytes(java.nio.charset.StandardCharsets.UTF_8)
                )
        );


        org.springframework.data.redis.stream.StreamListener<String, org.springframework.data.redis.connection.stream.MapRecord<String, String, String>> streamListener1 =
                message -> log.info("Consumer 1 Received MessageId: {}, Stream: {}, Body: {}",
                        message.getId(),
                        message.getStream(),
                        message.getValue());

        org.springframework.data.redis.stream.StreamListener<String, org.springframework.data.redis.connection.stream.MapRecord<String, String, String>> streamListener2 =
                message -> log.info("Consumer 2 Received MessageId: {}, Stream: {}, Body: {}",
                        message.getId(),
                        message.getStream(),
                        message.getValue());

        var container = org.springframework.data.redis.stream.StreamMessageListenerContainer.create(connectionFactory, containerOptions);

        // 2. Register Consumer 1 (using receiveAutoAck to automatically XACK on success)
        container.receiveAutoAck(
                org.springframework.data.redis.connection.stream.Consumer.from(groupName, "consumer-1"),
                org.springframework.data.redis.connection.stream.StreamOffset.create(productStream, org.springframework.data.redis.connection.stream.ReadOffset.lastConsumed()),
                streamListener1
        );

        // 3. Register Consumer 2 in the same group
        container.receiveAutoAck(
                org.springframework.data.redis.connection.stream.Consumer.from(groupName, "consumer-2"),
                org.springframework.data.redis.connection.stream.StreamOffset.create(productStream, org.springframework.data.redis.connection.stream.ReadOffset.lastConsumed()),
                streamListener2
        );

        return container;
    }


    @org.springframework.context.annotation.Bean
org.springframework.boot.ApplicationRunner streamGroupRunner(org.springframework.data.redis.core.StringRedisTemplate template)
    {
        return args -> {

            log.info("Waiting before publishing");
            Thread.sleep(1000);


            for (int i = 0; i < productCount; i++) {

                var key = nyla.solutions.core.util.Text.random().pick("Apple", "Banana", "Cherry");
                var record = org.springframework.data.redis.connection.stream.StreamRecords.string(java.util.Map.of(key,key+ java.time.Instant.now()))
                        .withStreamKey(productStream);

                template.opsForStream().add(record);

                log.info("Published: " + record.getValue());
            }



        };
    }
}
