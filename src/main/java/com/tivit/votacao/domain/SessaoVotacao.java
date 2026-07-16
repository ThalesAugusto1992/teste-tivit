package com.tivit.votacao.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "sessao_votacao")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SessaoVotacao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "pauta_id", nullable = false)
    private Pauta pauta;

    @Column(name = "aberta_em", nullable = false)
    private Instant abertaEm;

    @Column(name = "fecha_em", nullable = false)
    private Instant fechaEm;

    @Column(name = "duracao_segundos", nullable = false)
    private int duracaoSegundos;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatusSessao status;

    @Column(name = "total_votos_sim")
    private Long totalVotosSim;

    @Column(name = "total_votos_nao")
    private Long totalVotosNao;

    @Column(name = "fechada_em")
    private Instant fechadaEm;

    @Version
    private Long version;

    public boolean isExpirada(Instant agora) {
        return !agora.isBefore(fechaEm);
    }
}
