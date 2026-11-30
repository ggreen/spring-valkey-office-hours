package io.cloudnativedata.spring.valkey.office.hours.service;

import io.cloudnativedata.spring.valkey.office.hours.domains.Product;
import io.cloudnativedata.spring.valkey.office.hours.domains.ProductPriceChangeEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import nyla.solutions.core.patterns.integration.Publisher;
import org.springframework.data.redis.connection.MessageListener;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;

/**
 * Event-driven data: price changes are published to a Valkey pub/sub channel.
 * Any app instance subscribed to the channel pushes them to its browsers over SSE.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ProductEvents implements MessageListener {

    public static final String CHANNEL = "product-events";

    private final StringRedisTemplate redis;
    private final Publisher<ProductPriceChangeEvent> productUpdatePublisher;
    private final JsonMapper jsonMapper = new JsonMapper();

    public void publishPriceChange(Product before, Product after) {

        var newEvent = ProductPriceChangeEvent.builder()
                .id(before.getId())
                .oldPrice(before.getPrice())
                .newPrice(after.getPrice())
                .name(before.getName())
                .at(after.getUpdatedAt())
                .build();

        redis.convertAndSend(CHANNEL, jsonMapper.writeValueAsString(newEvent));
    }


    @Override
    public void onMessage(org.springframework.data.redis.connection.Message message, byte[] pattern) {
        var body = new String(message.getBody(), StandardCharsets.UTF_8);

        log.info("Sending message event message: {}", body);

        productUpdatePublisher.send(jsonMapper.readValue(body, ProductPriceChangeEvent.class));
  }

}
