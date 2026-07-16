package com.tivit.votacao.domain;

public enum ResultadoVotacao {
    APROVADA,
    REJEITADA,
    EMPATE;

    public static ResultadoVotacao apurar(long totalSim, long totalNao) {
        if (totalSim > totalNao) {
            return APROVADA;
        }
        if (totalNao > totalSim) {
            return REJEITADA;
        }
        return EMPATE;
    }
}
