package com.tivit.votacao.exception;

import org.springframework.http.HttpStatus;

public class SessaoJaExisteException extends VotacaoException {

    public SessaoJaExisteException(Long pautaId) {
        super(HttpStatus.CONFLICT, "Ja existe uma sessao de votacao para a pauta " + pautaId);
    }
}
