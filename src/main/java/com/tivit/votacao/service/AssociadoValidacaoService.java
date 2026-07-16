package com.tivit.votacao.service;

/**
 * Integracao com o sistema externo que informa, a partir do CPF, se um
 * associado esta apto a votar (Tarefa Bonus 1).
 */
public interface AssociadoValidacaoService {

    /**
     * Lanca uma {@link com.tivit.votacao.exception.VotacaoException} caso o
     * associado nao possa votar (CPF invalido, UNABLE_TO_VOTE ou falha de
     * comunicacao com o servico externo em modo fail-closed). Retorna
     * normalmente quando o voto pode prosseguir.
     */
    void validarPodeVotar(String cpf);
}
