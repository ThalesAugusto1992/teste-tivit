package com.tivit.votacao.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "votacao.scheduler")
public record SchedulerProperties(
        long fechamentoFixedDelayMs
) {
}
