package com.tivit.votacao.dto;

import com.tivit.votacao.domain.OpcaoVoto;
import com.tivit.votacao.domain.Voto;

import java.time.Instant;

public record VotoResponse(
        Long id,
        Long sessaoId,
        String associadoId,
        OpcaoVoto voto,
        Instant votadoEm
) {
    public static VotoResponse from(Voto voto) {
        return new VotoResponse(
                voto.getId(),
                voto.getSessao().getId(),
                voto.getAssociadoId(),
                voto.getOpcao(),
                voto.getVotadoEm()
        );
    }
}
