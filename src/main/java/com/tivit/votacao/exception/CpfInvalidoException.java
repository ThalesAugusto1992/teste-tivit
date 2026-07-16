package com.tivit.votacao.exception;

import org.springframework.http.HttpStatus;

public class CpfInvalidoException extends VotacaoException {

    public CpfInvalidoException(String cpf) {
        super(HttpStatus.UNPROCESSABLE_ENTITY, "CPF invalido: " + cpf);
    }
}
