package com.tivit.votacao.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI votacaoOpenAPI() {
        return new OpenAPI().info(new Info()
                .title("API de Votacao - Cooperativismo")
                .description("""
                        API para cadastro de pautas, abertura de sessoes de votacao e apuracao de resultados.

                        Versionamento: a API e versionada via path (/api/v1/...). Mudancas incompativeis
                        (breaking changes) sao publicadas sob um novo prefixo (/api/v2/...), permitindo que
                        clientes existentes continuem operando contra /api/v1 ate migrarem.
                        """)
                .version("v1"));
    }
}
