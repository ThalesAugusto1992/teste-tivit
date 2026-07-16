package com.tivit.votacao.repository;

import com.tivit.votacao.domain.SessaoVotacao;
import com.tivit.votacao.domain.StatusSessao;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;

public interface SessaoVotacaoRepository extends JpaRepository<SessaoVotacao, Long> {

    boolean existsByPautaId(Long pautaId);

    List<SessaoVotacao> findByStatusAndFechaEmLessThanEqual(StatusSessao status, Instant limite);
}
