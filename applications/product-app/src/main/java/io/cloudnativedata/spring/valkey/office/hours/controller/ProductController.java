package io.cloudnativedata.spring.valkey.office.hours.controller;

import io.cloudnativedata.spring.valkey.office.hours.domains.Product;
import io.cloudnativedata.spring.valkey.office.hours.domains.ProductViews;
import io.cloudnativedata.spring.valkey.office.hours.properties.ValkeyCacheProperties;
import io.cloudnativedata.spring.valkey.office.hours.service.ProductService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import nyla.solutions.core.patterns.integration.Subscriber;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Objects;

@Slf4j
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ProductController {

    private static final String VIEWS = "catalog:views";

    private final ProductService service;
    private final StringRedisTemplate stringTemplate;
    private final Subscriber<SseEmitter>  subscriber;
    private final ValkeyCacheProperties cacheProperties;


    @GetMapping("/products/{id}")
    public ResponseEntity<Product> getProduct(@PathVariable String id) {
        long start = System.nanoTime();
        var product = service.findProductById(id);
        long end = System.nanoTime();

        // Valkey sorted set as a real-time "most viewed" leaderboard
        stringTemplate.opsForZSet().incrementScore(VIEWS, id, 1);

        return ResponseEntity.ok()
                .header("X-Elapsed-Ms", "%.2f".formatted((end - start) / 1_000_000.0))
                .body(product);
    }

    @PutMapping("/products/{id}/price")
    public Product updatePrice(@PathVariable String id, @RequestParam BigDecimal price) {
        return service.updatePrice(id, price);
    }





    @GetMapping("/popular")
    public List<ProductViews> popular(@RequestParam(defaultValue = "5") int limit) {

        //retrieves the top (ex: top 5) members of a Redis Sorted Set (ZSET)
        // ordered by highest score first, including each member's score.
        var top = stringTemplate.opsForZSet().reverseRangeWithScores(VIEWS, 0, limit - 1);
        if (top == null)
            return List.of();

        return top.stream().map( t -> ProductViews.builder()
                .product(service.findProductById(t.getValue()))
                .views(Objects.requireNonNull(t.getScore()).longValue())
                .build()).toList();

    }

    @GetMapping(path = "/events", produces = "text/event-stream")
    public SseEmitter events() {

        SseEmitter emitter = new SseEmitter(0L);
        subscriber.accept(emitter);

        return emitter;
    }

    @ExceptionHandler(NoSuchElementException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public Map<String, String> notFound(NoSuchElementException e) {
        return Map.of("error", e.getMessage());
    }

    @PostMapping("/products/product")
    public void saveProduct(@RequestBody Product product) {

        this.service.saveProduct(product);

    }

    @DeleteMapping("/products")
    public void deleteAll() {
        log.info("Deleting all products");
        this.service.deleteAllProducts();

        stringTemplate.opsForZSet().getOperations().delete(VIEWS);
    }


    @GetMapping("ttl")
    public long getTtlDurationSeconds() {
        return this.cacheProperties.entryTtl().toSeconds();
    }
}
