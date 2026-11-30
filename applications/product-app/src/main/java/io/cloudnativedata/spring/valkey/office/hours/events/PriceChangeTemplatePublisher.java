package io.cloudnativedata.spring.valkey.office.hours.events;

import io.cloudnativedata.spring.valkey.office.hours.domains.Product;
import io.cloudnativedata.spring.valkey.office.hours.domains.ProductPriceChangeEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Component
@RequiredArgsConstructor
public class PriceChangeTemplatePublisher implements PriceChangePublisher {

    private final StringRedisTemplate redis;
    private final JsonMapper jsonMapper = new JsonMapper();

    @Override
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

}
