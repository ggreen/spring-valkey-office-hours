package io.cloudnativedata.spring.valkey.office.hours.controller;

import io.cloudnativedata.spring.valkey.office.hours.domains.Product;
import io.cloudnativedata.spring.valkey.office.hours.properties.ValkeyCacheProperties;
import io.cloudnativedata.spring.valkey.office.hours.service.ProductService;
import nyla.solutions.core.patterns.creational.generator.JavaBeanGeneratorCreator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductControllerTest {


    @Mock
    private ProductService service;

    @Mock
    private StringRedisTemplate redis;


    @InjectMocks
    private ProductController subject;

    private final Product product = JavaBeanGeneratorCreator.of(Product.class).create();
    @Mock
    private ZSetOperations<String, String> opsForZSet;
    @Mock
    private ValkeyCacheProperties cacheProperties;

    @Test
    void saveProduct() {

        subject.saveProduct(product);

        verify(service).saveProduct(any());
    }

    @Test
    void delete() {

        when(redis.opsForZSet()).thenReturn(opsForZSet);
        when(opsForZSet.getOperations()).thenReturn(redis);
        subject.deleteAll();

        verify(service).deleteAllProducts();
    }


    @Test
    void getTtlValue() {

        var expected = Duration.ofHours(1);
        when(this.cacheProperties.entryTtl()).thenReturn(expected);

        var actual = subject.getTtlDurationSeconds();
        assertThat(actual).isEqualTo(expected.toSeconds());

    }
}