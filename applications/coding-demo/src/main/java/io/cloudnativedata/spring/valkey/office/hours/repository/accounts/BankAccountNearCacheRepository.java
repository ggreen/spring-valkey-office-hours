package io.cloudnativedata.spring.valkey.office.hours.repository.accounts;

import com.github.benmanes.caffeine.cache.Cache;
import io.cloudnativedata.spring.valkey.office.hours.domain.account.BankAccount;
import io.lettuce.core.api.StatefulRedisConnection;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import nyla.solutions.core.patterns.repository.FindByIdRepository;
import nyla.solutions.core.patterns.repository.SaveRepository;
import org.jspecify.annotations.NonNull;
import tools.jackson.databind.json.JsonMapper;

import java.util.Optional;

@SuppressWarnings("unchecked")
@RequiredArgsConstructor
@Slf4j
public class BankAccountNearCacheRepository implements FindByIdRepository<BankAccount,String>, SaveRepository<BankAccount>
{
    private final Cache<String, BankAccount> cache;
    private final StatefulRedisConnection<String, String> writer;
    private final StatefulRedisConnection<String, String> read;
    private final JsonMapper mapper = new JsonMapper();
    private static final String prefix = "product:";

    public void evict(String key) {
        log.info("evict account: {}", key);
        cache.invalidate(toKey(key));
    }

    public BankAccount save(BankAccount account) {
        writer.sync().set(toKey(account.getId()), mapper.writeValueAsString(account));
        return account;
    }


    @Override
    public Optional<BankAccount> findById(String bankAccountKey) {

        var key = toKey(bankAccountKey);
        log.info("get account: {}", key);

        var account = cache.getIfPresent(key);
        if(account == null)
        {
            var value = this.read.sync().get(key);
            log.info("Got account from server: {}", value);
            if(value != null)
            {
                account = mapper.readValue(value, BankAccount.class);
                cache.put(key,account);
            }
        }
        else
            log.info("Got account from cache: {}", account);

        return account == null? Optional.empty(): Optional.of(account);
    }


    private static @NonNull String toKey(String bankAccountKey) {
        if(bankAccountKey.startsWith(prefix))
            return bankAccountKey;

        return prefix + bankAccountKey;
    }
}
