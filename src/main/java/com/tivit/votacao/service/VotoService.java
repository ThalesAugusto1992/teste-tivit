package com.tivit.votacao.service;

import com.tivit.votacao.domain.SessaoVotacao;
import com.tivit.votacao.domain.StatusSessao;
import com.tivit.votacao.domain.Voto;
import com.tivit.votacao.dto.VotoRequest;
import com.tivit.votacao.exception.SessaoFechadaException;
import com.tivit.votacao.exception.VotoDuplicadoException;
import com.tivit.votacao.repository.VotoRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
@Transactional
public class VotoService {

    private final VotoRepository votoRepository;
    private final SessaoVotacaoService sessaoVotacaoService;
    private final AssociadoValidacaoService associadoValidacaoService;

    public VotoService(VotoRepository votoRepository,
                        SessaoVotacaoService sessaoVotacaoService,
                        AssociadoValidacaoService associadoValidacaoService) {
        this.votoRepository = votoRepository;
        this.sessaoVotacaoService = sessaoVotacaoService;
        this.associadoValidacaoService = associadoValidacaoService;
    }

    public Voto votar(Long sessaoId, VotoRequest request) {
        SessaoVotacao sessao = sessaoVotacaoService.buscarPorId(sessaoId);
        Instant agora = Instant.now();

        if (sessao.getStatus() != StatusSessao.ABERTA || sessao.isExpirada(agora)) {
            throw new SessaoFechadaException(sessaoId);
        }

        if (votoRepository.existsBySessaoIdAndAssociadoId(sessaoId, request.associadoId())) {
            throw new VotoDuplicadoException(request.associadoId());
        }

        associadoValidacaoService.validarPodeVotar(request.associadoId());

        Voto voto = Voto.builder()
                .sessao(sessao)
                .associadoId(request.associadoId())
                .opcao(request.voto())
                .votadoEm(agora)
                .build();

        try {
            return votoRepository.save(voto);
        } catch (DataIntegrityViolationException e) {
            throw new VotoDuplicadoException(request.associadoId());
        }
    }
}
