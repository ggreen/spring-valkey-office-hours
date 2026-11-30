package io.cloudnativedata.spring.valkey.office.hours;

import io.cloudnativedata.spring.valkey.office.hours.domains.Product;
import io.cloudnativedata.spring.valkey.office.hours.repository.ProductKeyValueRepository;
import io.cloudnativedata.spring.valkey.office.hours.repository.ProductionJpaRepository;
import io.cloudnativedata.spring.valkey.office.hours.repository.entity.ProductEntity;
import lombok.extern.slf4j.Slf4j;
import nyla.solutions.core.patterns.creational.generator.JavaBeanGeneratorCreator;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.RedisSystemException;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.connection.stream.*;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.serializer.RedisSerializer;
import org.springframework.data.redis.stream.StreamListener;
import org.springframework.data.redis.stream.StreamMessageListenerContainer;
import org.springframework.util.Assert;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

@Configuration
@Slf4j
public class StreamsGroupDemoConfig {

    @Value("${productCount:10000}")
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


    @Bean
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


//    @Bean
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


//    @Bean
    ApplicationRunner oracleComparisonThroughput(ProductionJpaRepository postgresRepository,
                                                 ProductKeyValueRepository valkeyRepository) {
        return args -> {
            log.info("Starting Oracle throughput benchmark count: {}", productCount);
            var oracleRecords = JavaBeanGeneratorCreator.of(ProductEntity.class).createCollection(productCount);

            long start = System.nanoTime();
            for (var record : oracleRecords)
                postgresRepository.save(record);

            long end = System.nanoTime();

            double elapsedSeconds = (end - start) / 1_000_000_000.0;
            double oracleWritesPerSecond = oracleRecords.size() / elapsedSeconds;

            log.info("Oracle Writes per second: {}", String.format("%.2f", oracleWritesPerSecond));

            log.info("Starting Valkey throughput benchmark count: {}", productCount);
            var records = JavaBeanGeneratorCreator.of(Product.class).createCollection(productCount);

            start = System.nanoTime();

            for (var record : records)
                valkeyRepository.save(record);

            end = System.nanoTime();

            elapsedSeconds = (end - start) / 1_000_000_000.0;
            var valkeyWritesPerSecond = records.size() / elapsedSeconds;

            log.info("Valkey Writes per second: {}", String.format("%.2f", valkeyWritesPerSecond));


            double percentImprovement = ((valkeyWritesPerSecond - oracleWritesPerSecond) / oracleWritesPerSecond) * 100.0;
            double speedupMultiplier = valkeyWritesPerSecond / oracleWritesPerSecond;

            log.info("Improvement - Valkey is: {}% ({}x faster)",
                    String.format("%.2f", percentImprovement),
                    String.format("%.2f", speedupMultiplier));

        };
    }

//    @Bean
    ApplicationRunner reads(ProductKeyValueRepository valkeyRepository,ProductionJpaRepository oracleRepository){
        return args -> {


            Product product = JavaBeanGeneratorCreator.of(Product.class).create();
            valkeyRepository.save(product);

            Assert.isTrue(valkeyRepository.findById(product.getId()).isPresent(),"Has Record");

            long start = System.nanoTime();
            int iterations = 100;
            for (int i = 0; i < iterations; i++) {
                valkeyRepository.findById(product.getId());
            }
            long end = System.nanoTime();

            long totalNs = end - start;
            double avgLatencyMs = (totalNs / (double) iterations) / 1_000_000.0;
            double avgLatencyUs = (totalNs / (double) iterations) / 1_000.0;

            log.info("Valkey Average latency: {} ms ({} µs)",
                    String.format("%.4f", avgLatencyMs),
                    String.format("%.2f", avgLatencyUs));


            var productEntity = JavaBeanGeneratorCreator.of(ProductEntity.class).create();
            oracleRepository.save(productEntity);

            Assert.isTrue(oracleRepository.findById(productEntity.getProductId()).isPresent(),"Has Record");

             start = System.nanoTime();
            for (int i = 0; i < iterations; i++) {
                oracleRepository.findById(productEntity.getProductId());
            }
             end = System.nanoTime();

            totalNs = end - start;
             avgLatencyMs = (totalNs / (double) iterations) / 1_000_000.0;
             avgLatencyUs = (totalNs / (double) iterations) / 1_000.0;

            log.info("Oracle Average latency: {} ms ({} µs)",
                    String.format("%.4f", avgLatencyMs),
                    String.format("%.2f", avgLatencyUs));


        };
    }

}
