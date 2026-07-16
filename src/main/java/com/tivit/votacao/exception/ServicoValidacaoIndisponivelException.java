package com.tivit.votacao.exception;

import org.springframework.http.HttpStatus;

public class ServicoValidacaoIndisponivelException extends VotacaoException {

    public ServicoValidacaoIndisponivelException(String cpf, Throwable causa) {
        super(HttpStatus.SERVICE_UNAVAILABLE,
                "Nao foi possivel validar o associado " + cpf + " no momento: servico externo indisponivel");
        initCause(causa);
    }
}
