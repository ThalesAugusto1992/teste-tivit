package com.tivit.votacao.exception;

import org.springframework.http.HttpStatus;

public class PautaNaoEncontradaException extends VotacaoException {

    public PautaNaoEncontradaException(Long pautaId) {
        super(HttpStatus.NOT_FOUND, "Pauta nao encontrada com id " + pautaId);
    }
}
