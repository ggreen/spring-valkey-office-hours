package io.cloudnativedata.spring.valkey.office.hours.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "app.cache")
public record ValkeyCacheProperties(
        Duration entryTtl,
        String prefix) {
}