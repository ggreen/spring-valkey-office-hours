package io.cloudnativedata.spring.valkey.office.hours.repository.accounts;

import com.github.benmanes.caffeine.cache.Cache;
import io.cloudnativedata.spring.valkey.office.hours.domain.account.BankAccount;
import io.lettuce.core.pubsub.RedisPubSubAdapter;
import io.lettuce.core.support.caching.CacheAccessor;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
@Slf4j
public class BankAccountNearCacheRepository extends RedisPubSubAdapter<String, String> implements CacheAccessor<String, BankAccount>
{
    private final Cache<String, BankAccount> cache;
    private final BankAccountKeyValueRepository valkeyRepository;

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
    public BankAccount get(String key) {
        log.info("get account: {}", key);

        this.valkeyRepository.findById(key).orElse(null);

        var account = cache.getIfPresent(key);
        if(account == null)
        {
            account = this.valkeyRepository.findById(key).orElse(null);
            if(account != null)
            {
                cache.put(key,account);
            }
        }
        return account;
    }

    @Override
    public void put(String key, BankAccount value) {
        cache.put(key,value);
        valkeyRepository.save(value);
    }

    @Override
    public void evict(String key) {
        log.info("evict account: {}", key);
        cache.invalidate(key);
    }
}
