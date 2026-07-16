package com.tivit.votacao.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CriarPautaRequest(

        @NotBlank(message = "titulo e obrigatorio")
        @Size(max = 200, message = "titulo deve ter no maximo 200 caracteres")
        String titulo,

        @Size(max = 2000, message = "descricao deve ter no maximo 2000 caracteres")
        String descricao
) {
}
