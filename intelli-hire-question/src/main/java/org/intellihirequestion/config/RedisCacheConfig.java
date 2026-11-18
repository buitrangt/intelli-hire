package org.aibles.intellihirequestion.config;

import java.time.Duration;
import org.springframework.boot.autoconfigure.cache.RedisCacheManagerBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;

/**
 * Catalogue caches live 1h (spec section 6); random-question id pools live 5 minutes.
 * Keys are "{cacheName}:{key}" (single colon) so they match the documented names
 * (difficulties:all, topics:tree, questions:random:{filterKey}). Values use JDK serialization,
 * so every cached DTO implements Serializable.
 */
@Configuration
public class RedisCacheConfig {

    static final Duration DEFAULT_TTL = Duration.ofHours(1);
    static final Duration RANDOM_TTL = Duration.ofMinutes(5);

    @Bean
    public RedisCacheConfiguration redisCacheConfiguration() {
        return RedisCacheConfiguration.defaultCacheConfig()
                .entryTtl(DEFAULT_TTL)
                .computePrefixWith(name -> name + ":")
                .disableCachingNullValues();
    }

    @Bean
    public RedisCacheManagerBuilderCustomizer randomQuestionCacheTtl(RedisCacheConfiguration base) {
        return builder -> builder.withCacheConfiguration(CacheNames.RANDOM_QUESTIONS, base.entryTtl(RANDOM_TTL));
    }
}
