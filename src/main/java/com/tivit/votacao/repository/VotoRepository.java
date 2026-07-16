package com.tivit.votacao.repository;

import com.tivit.votacao.domain.OpcaoVoto;
import com.tivit.votacao.domain.Voto;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VotoRepository extends JpaRepository<Voto, Long> {

    boolean existsBySessaoIdAndAssociadoId(Long sessaoId, String associadoId);

    long countBySessaoIdAndOpcao(Long sessaoId, OpcaoVoto opcao);
}
