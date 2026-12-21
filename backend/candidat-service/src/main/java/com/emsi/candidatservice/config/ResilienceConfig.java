package com.emsi.candidatservice.config;

import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.caffeine.CaffeineCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.PropertySource;

import java.time.Duration;

/**
 * Résilience des appels OpenFeign (TP V6) : cache Caffeine de repli et valeurs par défaut Resilience4j.
 * Les valeurs de {@code resilience.properties} ont la priorité la plus basse : celles du Config Server les remplacent.
 */
@Configuration
@EnableCaching
@PropertySource("classpath:resilience.properties")
public class ResilienceConfig {

    @Bean
    public CacheManager cacheManager() {
        CaffeineCacheManager manager = new CaffeineCacheManager("fichiers", "recruteursKc");
        manager.setCaffeine(Caffeine.newBuilder()
                .expireAfterWrite(Duration.ofMinutes(10))
                .maximumSize(1000));
        return manager;
    }
}
