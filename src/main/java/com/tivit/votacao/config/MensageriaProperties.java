package com.tivit.votacao.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "votacao.mensageria")
public record MensageriaProperties(
        String exchange,
        String routingKey,
        String queue
) {
}
