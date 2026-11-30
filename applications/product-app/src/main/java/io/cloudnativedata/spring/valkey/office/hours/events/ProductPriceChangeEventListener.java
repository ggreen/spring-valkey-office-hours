package io.cloudnativedata.spring.valkey.office.hours.events;

import io.cloudnativedata.spring.valkey.office.hours.domains.ProductPriceChangeEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import nyla.solutions.core.patterns.integration.Publisher;
import org.springframework.data.redis.connection.Message;
import org.springframework.data.redis.connection.MessageListener;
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
public class ProductPriceChangeEventListener implements MessageListener {

    private final Publisher<ProductPriceChangeEvent> productUpdatePublisher;
    private final JsonMapper jsonMapper = new JsonMapper();

    @Override
    public void onMessage(Message message, byte[] pattern) {
        var body = new String(message.getBody(), StandardCharsets.UTF_8);

        log.info("Sending message event message: {}", body);

        productUpdatePublisher.send(jsonMapper.readValue(body, ProductPriceChangeEvent.class));
  }
}
