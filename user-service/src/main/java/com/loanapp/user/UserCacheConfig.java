package com.loanapp.user;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.cache.RedisCacheManagerBuilderCustomizer;
import org.springframework.cache.annotation.CachingConfigurer;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.interceptor.CacheErrorHandler;
import org.springframework.cache.interceptor.LoggingCacheErrorHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.serializer.Jackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext.SerializationPair;

import java.time.Duration;

/**
 * Redis cache for user profiles (cache name "users", key = user id, value = UserResponse as JSON).
 *
 * order: the cache proxy runs OUTSIDE the transaction proxy, so @CacheEvict removes an entry only
 * after the update/delete has been committed. Otherwise another request could read the old row in
 * between and put it back in the cache.
 */
@Configuration
@EnableCaching(order = Ordered.LOWEST_PRECEDENCE - 1)
public class UserCacheConfig implements CachingConfigurer {

    public static final String USERS = "users";

    /**
     * How the "users" cache is stored in Redis:
     *  - TTL: every entry expires on its own after user-cache.ttl (10 minutes), a safety net in case
     *    an eviction is ever missed.
     *  - JSON for UserResponse, so you can read the values with redis-cli (key "users::5").
     *  - null is never cached.
     */
    @Bean
    public RedisCacheManagerBuilderCustomizer userCacheCustomizer(ObjectMapper objectMapper,
                                                                  @Value("${user-cache.ttl}") Duration ttl) {
        return builder -> builder.withCacheConfiguration(USERS, RedisCacheConfiguration.defaultCacheConfig()
                .entryTtl(ttl)
                .disableCachingNullValues()
                .serializeValuesWith(SerializationPair.fromSerializer(
                        new Jackson2JsonRedisSerializer<>(objectMapper, UserResponse.class))));
    }

    /**
     * If Redis is down or slow, a cache read or write fails. Instead of failing the request, log a
     * warning and carry on: a failed read just means "not cached", so the user is read from MySQL.
     * The cache makes things faster; it must never be the reason a request fails.
     */
    @Override
    public CacheErrorHandler errorHandler() {
        return new LoggingCacheErrorHandler(false);
    }
}
