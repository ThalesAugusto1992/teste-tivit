package com.tivit.votacao.exception;

import org.springframework.http.HttpStatus;

public class SessaoNaoEncontradaException extends VotacaoException {

    public SessaoNaoEncontradaException(Long sessaoId) {
        super(HttpStatus.NOT_FOUND, "Sessao de votacao nao encontrada com id " + sessaoId);
    }
}
