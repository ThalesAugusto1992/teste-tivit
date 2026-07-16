package com.tivit.votacao.dto;

import com.tivit.votacao.domain.ResultadoVotacao;
import com.tivit.votacao.domain.StatusSessao;

public record ResultadoResponse(
        Long sessaoId,
        Long pautaId,
        String pautaTitulo,
        StatusSessao status,
        long totalVotosSim,
        long totalVotosNao,
        long totalVotos,
        ResultadoVotacao resultado
) {
}
