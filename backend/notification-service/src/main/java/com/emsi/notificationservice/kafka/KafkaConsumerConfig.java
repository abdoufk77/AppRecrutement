package com.emsi.notificationservice.kafka;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Politique d'échec des consommateurs : 3 tentatives au total (1 essai + 2 reprises espacées d'1 s), puis le
 * message est abandonné avec un log ERROR (topic, partition, offset, eventId) pour ne pas bloquer la partition.
 */
@Configuration
public class KafkaConsumerConfig {

    private static final Logger log = LoggerFactory.getLogger(KafkaConsumerConfig.class);
    private static final Pattern EVENT_ID = Pattern.compile("\"eventId\"\\s*:\\s*\"([0-9a-fA-F-]{36})\"");

    @Bean
    public DefaultErrorHandler kafkaErrorHandler() {
        return new DefaultErrorHandler((record, exception) -> {
            String eventId = "?";
            if (record.value() instanceof String json) {
                Matcher m = EVENT_ID.matcher(json);
                if (m.find()) {
                    eventId = m.group(1);
                }
            }
            log.error("Message abandonné après 3 tentatives : topic={} partition={} offset={} eventId={} cause={}",
                    record.topic(), record.partition(), record.offset(), eventId, exception.toString());
        }, new FixedBackOff(1000L, 2L));
    }
}
