package com.tivit.votacao.exception;

import org.springframework.http.HttpStatus;

public class VotoDuplicadoException extends VotacaoException {

    public VotoDuplicadoException(String associadoId) {
        super(HttpStatus.CONFLICT, "Associado " + associadoId + " ja votou nesta sessao");
    }
}
