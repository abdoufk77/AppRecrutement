package com.emsi.iaservice.outbox;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Active les tâches planifiées (relais outbox). */
@Configuration
@EnableScheduling
public class OutboxConfig {
}
