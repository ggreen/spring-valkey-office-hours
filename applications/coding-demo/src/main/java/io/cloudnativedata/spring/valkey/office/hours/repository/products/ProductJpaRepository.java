package io.cloudnativedata.spring.valkey.office.hours.repository.products;

import io.cloudnativedata.spring.valkey.office.hours.repository.products.entity.ProductEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ProductJpaRepository extends JpaRepository<ProductEntity,String> {
}
