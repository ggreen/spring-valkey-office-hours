package io.cloudnativedata.spring.valkey.office.hours.events;

import io.cloudnativedata.spring.valkey.office.hours.domains.ProductPriceChangeEvent;
import lombok.extern.slf4j.Slf4j;
import nyla.solutions.core.patterns.integration.Publisher;
import nyla.solutions.core.patterns.integration.Subscriber;
import org.springframework.context.annotation.Bean;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;


@Component
@Slf4j
public class ProductPriceSsePubSub implements Publisher<ProductPriceChangeEvent>, Subscriber<SseEmitter> {

    private final List<SseEmitter> emitters = new CopyOnWriteArrayList<>();
    private final JsonMapper mapper  = new JsonMapper();

    @Bean
    List<SseEmitter> emitters()
    {
        return emitters;
    }


    @Override
    public void send(ProductPriceChangeEvent event) {
        for (SseEmitter emitter : emitters) {
            try {
                log.info("Sending message event message: {}", event);
                emitter.send(SseEmitter.event().name("price-update")
                        .data(mapper.writeValueAsString(event)));

            } catch (IOException | IllegalStateException e) {
                emitters.remove(emitter);
            }
        }
    }

    @Override
    public void receive(SseEmitter emitter) {

        emitter.onCompletion(() -> emitters.remove(emitter));
        emitter.onTimeout(() -> emitters.remove(emitter));
        emitter.onError(e -> emitters.remove(emitter));

        emitters.add(emitter);
    }
}
