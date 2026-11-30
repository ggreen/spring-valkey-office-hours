package io.cloudnativedata.spring.valkey.office.hours.domains;

import lombok.Builder;

@Builder
public record ProductEvent(String event, String data) {
}
