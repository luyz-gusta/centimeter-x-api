package com.fiap.centimeterx.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Habilita {@code @Scheduled} no contexto. O ingestor GNSS decide se roda via
 * {@code @ConditionalOnProperty} próprio, então manter o EnableScheduling sempre
 * ativo não tem efeito colateral.
 */
@Configuration
@EnableScheduling
public class SchedulingConfig {
}
