package io.cloudnativedata.spring.valkey.office.hours.events;

import io.cloudnativedata.spring.valkey.office.hours.domains.Product;
import nyla.solutions.core.patterns.creational.generator.JavaBeanGeneratorCreator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class PriceChangeTemplatePublisherTest {

    @Mock
    private StringRedisTemplate redis;

    @InjectMocks
    private PriceChangeTemplatePublisher subject;

    private final Product before = JavaBeanGeneratorCreator.of(Product.class).create();
    private final Product after = JavaBeanGeneratorCreator.of(Product.class).create();

    @Test
    void change() {
        subject.publishPriceChange(before,after);

        verify(redis).convertAndSend(anyString(),anyString());

    }
}