package com.tivit.votacao.dto;

import com.tivit.votacao.domain.OpcaoVoto;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record VotoRequest(

        @Pattern(regexp = "\\d{11}", message = "associadoId deve ser um CPF valido com 11 digitos numericos")
        String associadoId,

        @NotNull(message = "voto e obrigatorio (SIM ou NAO)")
        OpcaoVoto voto
) {
}
