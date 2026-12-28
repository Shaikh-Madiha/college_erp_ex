package in.college.erp.modules.auth.security;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

@Service
@Slf4j
public class TokenBlacklistService {

    private static final String BLACKLIST_KEY_PREFIX = "erp:auth:blacklist:";

    private final StringRedisTemplate redisTemplate;

    // In-memory fallback if Redis is unavailable
    private final Map<String, Long> memoryBlacklist = new ConcurrentHashMap<>();

    public TokenBlacklistService(@Autowired(required = false) StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
        if (redisTemplate == null) {
            log.warn("StringRedisTemplate bean not available. Using local in-memory token blacklist.");
        }
    }

    public void blacklistToken(String jtiOrToken, long remainingTtlMs) {
        if (jtiOrToken == null || remainingTtlMs <= 0) {
            return;
        }

        String key = BLACKLIST_KEY_PREFIX + jtiOrToken;
        if (redisTemplate != null) {
            try {
                redisTemplate.opsForValue().set(key, "revoked", remainingTtlMs, TimeUnit.MILLISECONDS);
                log.debug("Token {} blacklisted in Redis for {} ms", jtiOrToken, remainingTtlMs);
                return;
            } catch (Exception e) {
                log.warn("Failed to reach Redis to blacklist token, falling back to in-memory store: {}", e.getMessage());
            }
        }

        // Memory fallback
        long expiryTime = System.currentTimeMillis() + remainingTtlMs;
        memoryBlacklist.put(key, expiryTime);
    }

    public boolean isBlacklisted(String jtiOrToken) {
        if (jtiOrToken == null) {
            return false;
        }

        String key = BLACKLIST_KEY_PREFIX + jtiOrToken;
        if (redisTemplate != null) {
            try {
                Boolean hasKey = redisTemplate.hasKey(key);
                if (Boolean.TRUE.equals(hasKey)) {
                    return true;
                }
            } catch (Exception e) {
                log.warn("Failed to check Redis blacklist, checking in-memory store: {}", e.getMessage());
            }
        }

        Long expiry = memoryBlacklist.get(key);
        if (expiry == null) {
            return false;
        }

        if (System.currentTimeMillis() > expiry) {
            memoryBlacklist.remove(key);
            return false;
        }

        return true;
    }
}
