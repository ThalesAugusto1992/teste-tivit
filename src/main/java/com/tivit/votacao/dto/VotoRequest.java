package com.tivit.votacao.dto;

import com.tivit.votacao.domain.OpcaoVoto;
import jakarta.validation.constraints.NotNull;
import org.hibernate.validator.constraints.br.CPF;

public record VotoRequest(

        // Nota: Originalmente o fluxo integraria com o servico externo do Heroku.
        // Como a API externa esta fora do ar (Heroku), adotou-se a validacao local via @CPF.
        @CPF(message = "associadoId deve ser um CPF valido")
        String associadoId,

        @NotNull(message = "voto e obrigatorio (SIM ou NAO)")
        OpcaoVoto voto
) {
}
