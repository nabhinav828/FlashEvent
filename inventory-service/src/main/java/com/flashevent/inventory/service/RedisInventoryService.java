package com.flashevent.inventory.service;

import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Inventory in Redis with atomic Lua decrement and distributed lock.
 * Lock TTL (10s) ensures a crashed node does not hold the lock forever.
 */
@Service
public class RedisInventoryService {

    private static final String INVENTORY_KEY_PREFIX = "inventory:event:";
    private static final String LOCK_KEY_PREFIX = "lock:inventory:";
    /** Lock lease time: crashed server releases lock after this. */
    private static final long LOCK_LEASE_SECONDS = 10;

    private final StringRedisTemplate redisTemplate;
    private final RedissonClient redissonClient;
    private final DefaultRedisScript<Long> decrementScript;

    public RedisInventoryService(StringRedisTemplate redisTemplate,
                                 RedissonClient redissonClient) {
        this.redisTemplate = redisTemplate;
        this.redissonClient = redissonClient;
        // Lua: if current >= quantity then decrby and return new value; else return -1
        String lua = "local current = tonumber(redis.call('get', KEYS[1]) or '0') "
                + "if current >= tonumber(ARGV[1]) then "
                + "  return redis.call('decrby', KEYS[1], ARGV[1]) "
                + "else return -1 end";
        this.decrementScript = new DefaultRedisScript<>(lua, Long.class);
    }

    public boolean reserve(Long eventId, int quantity) {
        String inventoryKey = INVENTORY_KEY_PREFIX + eventId;
        String lockKey = LOCK_KEY_PREFIX + eventId;
        RLock lock = redissonClient.getLock(lockKey);
        try {
            boolean acquired = lock.tryLock(5, LOCK_LEASE_SECONDS, TimeUnit.SECONDS);
            if (!acquired) {
                return false;
            }
            Long result = redisTemplate.execute(decrementScript, List.of(inventoryKey), String.valueOf(quantity));
            return result != null && result >= 0;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        } finally {
            if (lock.isHeldByCurrentThread()) {
                lock.unlock();
            }
        }
    }

    public void release(Long eventId, int quantity) {
        String inventoryKey = INVENTORY_KEY_PREFIX + eventId;
        String lockKey = LOCK_KEY_PREFIX + eventId;
        RLock lock = redissonClient.getLock(lockKey);
        try {
            boolean acquired = lock.tryLock(5, LOCK_LEASE_SECONDS, TimeUnit.SECONDS);
            if (!acquired) {
                return;
            }
            redisTemplate.opsForValue().increment(inventoryKey, quantity);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            if (lock.isHeldByCurrentThread()) {
                lock.unlock();
            }
        }
    }

    public Integer getAvailable(Long eventId) {
        String key = INVENTORY_KEY_PREFIX + eventId;
        String val = redisTemplate.opsForValue().get(key);
        return val == null ? null : Integer.parseInt(val);
    }

    /** Set initial capacity (e.g. from admin or startup). */
    public void setCapacity(Long eventId, int totalSeats) {
        String key = INVENTORY_KEY_PREFIX + eventId;
        redisTemplate.opsForValue().set(key, String.valueOf(totalSeats));
    }
}
