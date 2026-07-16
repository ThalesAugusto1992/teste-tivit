package com.tivit.votacao.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "votacao.associado-validacao")
public record AssociadoValidacaoProperties(
        String baseUrl,
        boolean habilitado,
        int timeoutMs,
        boolean permitirEmCasoDeFalha
) {
}
