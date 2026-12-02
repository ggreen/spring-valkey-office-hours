package io.cloudnativedata.spring.valkey.office.hours.repository.accounts;

import com.github.benmanes.caffeine.cache.Cache;
import io.cloudnativedata.spring.valkey.office.hours.domain.account.BankAccount;
import io.lettuce.core.api.StatefulRedisConnection;
import io.lettuce.core.api.sync.RedisCommands;
import nyla.solutions.core.patterns.creational.generator.JavaBeanGeneratorCreator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tools.jackson.databind.json.JsonMapper;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BankAccountNearCacheRepositoryTest {

    @Mock
    private StatefulRedisConnection<String, String> reader;
    @Mock
    private StatefulRedisConnection<String, String> writer;

    @Mock
    private Cache<String, BankAccount> cache;

    @Mock
    private RedisCommands<String, String> stringCommand;

    private final BankAccount bankAccount = JavaBeanGeneratorCreator.of(BankAccount.class).create();
    private final JsonMapper mapper = new JsonMapper();


    private BankAccountNearCacheRepository subject;

    @BeforeEach
    void setUp() {
        subject = new BankAccountNearCacheRepository(
                cache, writer, reader);
    }


    @Test
    void evict() {
        subject.evict(bankAccount.getId());

        verify(cache).invalidate(anyString());

    }

    @Test
    void save() {

        when(writer.sync()).thenReturn(stringCommand);

        // Act
        BankAccount result = subject.save(bankAccount);


        verify(stringCommand).set(anyString(), anyString());
    }

    @Test
    void findById_whenPresentInCache_shouldReturnCachedAccountWithoutQueryingRedis() {

        when(cache.getIfPresent(anyString())).thenReturn(bankAccount);

        // Act
        Optional<BankAccount> result = subject.findById(bankAccount.getId());

        // Assert
        assertThat(result).containsSame(bankAccount);
        verify(cache).getIfPresent(anyString());
        verify(cache, never()).put(any(), any());
        verifyNoInteractions(reader);
    }

    @Test
    void findById_whenCacheMissAndPresentInRedis_shouldDeserializePutInCacheAndReturn() throws Exception {

        when(reader.sync()).thenReturn(stringCommand);

        // Arrange
        String jsonPayload = mapper.writeValueAsString(bankAccount);

        when(cache.getIfPresent(anyString())).thenReturn(null);
        when(reader.sync()).thenReturn(stringCommand);
        when(stringCommand.get(anyString())).thenReturn(jsonPayload);

        // Act
        Optional<BankAccount> result = subject.findById(bankAccount.getId());

        // Assert
        assertThat(result).contains(bankAccount);
        verify(stringCommand).get(anyString());
        verify(cache).put(anyString(), any());
    }

    @Test
    void findById_whenCacheMissAndMissingInRedis_shouldReturnEmptyWithoutCachingNull() {

        when(reader.sync()).thenReturn(stringCommand);

        // Arrange
        String accountId = "missing-999";
        String expectedKey = "bank:account:" + accountId; // Adjust to match your toKey() prefix

        when(cache.getIfPresent(anyString())).thenReturn(null);
        when(this.stringCommand.get(anyString())).thenReturn(null);

        // Act
        Optional<BankAccount> result = subject.findById(accountId);

        // Assert
        assertThat(result).isEmpty();
        verify(stringCommand).get(anyString());
        verify(cache, never()).put(any(), any());
    }
}
