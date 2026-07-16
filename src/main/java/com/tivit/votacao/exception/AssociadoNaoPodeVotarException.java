package com.tivit.votacao.exception;

import org.springframework.http.HttpStatus;

public class AssociadoNaoPodeVotarException extends VotacaoException {

    public AssociadoNaoPodeVotarException(String associadoId) {
        super(HttpStatus.FORBIDDEN, "Associado " + associadoId + " nao esta apto a votar (UNABLE_TO_VOTE)");
    }
}
