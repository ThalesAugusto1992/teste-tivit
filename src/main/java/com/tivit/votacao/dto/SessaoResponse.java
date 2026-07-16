package com.tivit.votacao.dto;

import com.tivit.votacao.domain.SessaoVotacao;
import com.tivit.votacao.domain.StatusSessao;

import java.time.Instant;

public record SessaoResponse(
        Long id,
        Long pautaId,
        String pautaTitulo,
        Instant abertaEm,
        Instant fechaEm,
        StatusSessao status
) {
    public static SessaoResponse from(SessaoVotacao sessao) {
        return new SessaoResponse(
                sessao.getId(),
                sessao.getPauta().getId(),
                sessao.getPauta().getTitulo(),
                sessao.getAbertaEm(),
                sessao.getFechaEm(),
                sessao.getStatus()
        );
    }
}
