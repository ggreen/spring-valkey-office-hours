package io.cloudnativedata.spring.valkey.office.hours.serialization;

import io.lettuce.core.codec.ByteArrayCodec;
import io.lettuce.core.codec.RedisCodec;
import io.lettuce.core.codec.StringCodec;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.serializer.SerializationException;
import tools.jackson.databind.json.JsonMapper;

import java.nio.ByteBuffer;

@RequiredArgsConstructor
@Slf4j
public class JacksonCodec<T> implements RedisCodec<String, T> {
    private final JsonMapper objectMapper;
    private final Class<? extends T> targetType;

    @Override
    public String decodeKey(ByteBuffer bytes) {
        return StringCodec.UTF8.decodeKey(bytes);
    }

    @Override
    public T decodeValue(ByteBuffer bytes) {
        log.info("Decoding key {}", decodeKey(bytes));
        if (bytes == null || !bytes.hasRemaining()) {
            return null;
        }
        try {
            byte[] array = ByteArrayCodec.INSTANCE.decodeValue(bytes);
            return objectMapper.readValue(array, targetType);
        } catch (Exception e) {
            throw new SerializationException("Failed to deserialize " + targetType.getSimpleName(), e);
        }
    }

    @Override
    public ByteBuffer encodeKey(String key) {
        log.info("Encoding key {}", key);
        return StringCodec.UTF8.encodeKey(key);
    }

    @Override
    public ByteBuffer encodeValue(T value) {
        log.info("Encoding value {}", value);
        if (value == null) {
            return ByteBuffer.allocate(0);
        }
        try {
            byte[] bytes = objectMapper.writeValueAsBytes(value);
            return ByteBuffer.wrap(bytes);
        } catch (Exception e) {
            throw new SerializationException("Failed to serialize " + targetType.getSimpleName(), e);
        }
    }
}
