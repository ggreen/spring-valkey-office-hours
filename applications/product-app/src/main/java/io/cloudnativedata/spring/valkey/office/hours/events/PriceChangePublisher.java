package io.cloudnativedata.spring.valkey.office.hours.events;

import io.cloudnativedata.spring.valkey.office.hours.domains.Product;

public interface PriceChangePublisher {
    String CHANNEL = "product-events";
    void publishPriceChange(Product before, Product after);
}
