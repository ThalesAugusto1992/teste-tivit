package com.tivit.votacao.dto;

import jakarta.validation.constraints.Positive;

public record AbrirSessaoRequest(

        @Positive(message = "duracaoSegundos deve ser positivo")
        Integer duracaoSegundos
) {
}
