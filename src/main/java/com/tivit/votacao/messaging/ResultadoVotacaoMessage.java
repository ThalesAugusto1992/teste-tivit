package com.tivit.votacao.messaging;

import com.tivit.votacao.domain.ResultadoVotacao;

import java.time.Instant;

public record ResultadoVotacaoMessage(
        Long sessaoId,
        Long pautaId,
        String pautaTitulo,
        long totalVotosSim,
        long totalVotosNao,
        ResultadoVotacao resultado,
        Instant fechadaEm
) {
}
