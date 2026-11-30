package io.cloudnativedata.spring.valkey.office.hours.events;

import io.cloudnativedata.spring.valkey.office.hours.domains.ProductPriceChangeEvent;
import lombok.SneakyThrows;
import nyla.solutions.core.patterns.creational.generator.JavaBeanGeneratorCreator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class ProductPriceSsePubSubTest {


    @Mock
    private SseEmitter sseEmitter;

    @InjectMocks
    private ProductPriceSsePubSub subject;

    private final ProductPriceChangeEvent event = JavaBeanGeneratorCreator.of(ProductPriceChangeEvent.class).create();

    @SneakyThrows
    @Test
    void send() {

        subject.receive(sseEmitter);

        subject.send(event);

        verify(sseEmitter).send(any(SseEmitter.SseEventBuilder.class));
    }
}