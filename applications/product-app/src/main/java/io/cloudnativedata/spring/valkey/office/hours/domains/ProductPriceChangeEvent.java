package io.cloudnativedata.spring.valkey.office.hours.domains;

import lombok.Builder;

import java.math.BigDecimal;

@Builder
public record ProductPriceChangeEvent(
        String id, String name, BigDecimal oldPrice, BigDecimal newPrice, long at) {
}
