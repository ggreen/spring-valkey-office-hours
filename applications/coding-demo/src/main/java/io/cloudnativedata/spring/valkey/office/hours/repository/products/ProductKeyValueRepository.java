package io.cloudnativedata.spring.valkey.office.hours.repository.products;

import io.cloudnativedata.spring.valkey.office.hours.domains.Product;
import org.springframework.data.keyvalue.repository.KeyValueRepository;

public interface ProductKeyValueRepository extends KeyValueRepository<Product, String> {
}
