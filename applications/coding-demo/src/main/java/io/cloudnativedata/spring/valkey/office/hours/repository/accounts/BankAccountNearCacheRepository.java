package io.cloudnativedata.spring.valkey.office.hours.repository.accounts;

import com.github.benmanes.caffeine.cache.Cache;
import io.cloudnativedata.spring.valkey.office.hours.domain.account.BankAccount;
import io.lettuce.core.api.StatefulRedisConnection;
import io.lettuce.core.pubsub.RedisPubSubAdapter;
import io.lettuce.core.support.caching.CacheAccessor;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;
import tools.jackson.databind.json.JsonMapper;

@RequiredArgsConstructor
@Slf4j
public class BankAccountNearCacheRepository extends RedisPubSubAdapter<String, String> implements CacheAccessor<String, BankAccount>
{
    private final Cache<String, BankAccount> cache;
    private final StatefulRedisConnection<String, String> writer;
    private final StatefulRedisConnection<String, String> read;
    private final JsonMapper mapper = new JsonMapper();
    private static final String prefix = "product:";

    @Override
    public void message(String channel, String key) {
        /*
        if ("__redis__:invalidate".equals(channel) && key != null) {
                    cache.remove(key);
                    System.out.println("Invalidated: " + key);
                }
         */
        log.info("Received channel: {}, key: {}",channel, key);
    }

    @Override
    public BankAccount get(String bankAccountKey) {
        var key = toKey(bankAccountKey);
        log.info("get account: {}", key);

        var account = cache.getIfPresent(key);
        if(account == null)
        {
            var value = this.read.sync().get(key);
            log.info("Got account from server: {}", account);
            if(value != null)
            {
                account = mapper.readValue(value, BankAccount.class);
                cache.put(key,account);
            }
        }
        else
            log.info("Got account from cache: {}", account);
        return account;
    }

    @Override
    public void put(String bankAccountKey, BankAccount value) {
//        cache.put(key,value);
        this.writer.sync().set(toKey(bankAccountKey),mapper.writeValueAsString(value));
    }


    @Override
    public void evict(String key) {
        log.info("evict account: {}", key);
        cache.invalidate(toKey(key));
    }

    public void save(BankAccount account) {
        writer.sync().set(toKey(account.getId()), mapper.writeValueAsString(account));
    }


    private static @NonNull String toKey(String bankAccountKey) {
        if(bankAccountKey.startsWith(prefix))
            return bankAccountKey;

        return prefix + bankAccountKey;
    }
}
