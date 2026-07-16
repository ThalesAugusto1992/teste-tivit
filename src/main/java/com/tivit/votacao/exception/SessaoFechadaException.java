package com.tivit.votacao.exception;

import org.springframework.http.HttpStatus;

public class SessaoFechadaException extends VotacaoException {

    public SessaoFechadaException(Long sessaoId) {
        super(HttpStatus.UNPROCESSABLE_ENTITY, "Sessao de votacao " + sessaoId + " ja esta fechada");
    }
}
