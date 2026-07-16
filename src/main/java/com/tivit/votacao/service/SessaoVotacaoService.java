package com.tivit.votacao.service;

import com.tivit.votacao.config.SessaoProperties;
import com.tivit.votacao.domain.Pauta;
import com.tivit.votacao.domain.SessaoVotacao;
import com.tivit.votacao.domain.StatusSessao;
import com.tivit.votacao.dto.AbrirSessaoRequest;
import com.tivit.votacao.dto.ResultadoResponse;
import com.tivit.votacao.domain.ResultadoVotacao;
import com.tivit.votacao.exception.SessaoJaExisteException;
import com.tivit.votacao.exception.SessaoNaoEncontradaException;
import com.tivit.votacao.messaging.ResultadoVotacaoPublisher;
import com.tivit.votacao.repository.SessaoVotacaoRepository;
import com.tivit.votacao.repository.VotoRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
@Transactional
public class SessaoVotacaoService {

    private static final Logger log = LoggerFactory.getLogger(SessaoVotacaoService.class);

    private final SessaoVotacaoRepository sessaoRepository;
    private final VotoRepository votoRepository;
    private final PautaService pautaService;
    private final SessaoProperties sessaoProperties;
    private final ResultadoVotacaoPublisher publisher;

    public SessaoVotacaoService(SessaoVotacaoRepository sessaoRepository,
                                 VotoRepository votoRepository,
                                 PautaService pautaService,
                                 SessaoProperties sessaoProperties,
                                 ResultadoVotacaoPublisher publisher) {
        this.sessaoRepository = sessaoRepository;
        this.votoRepository = votoRepository;
        this.pautaService = pautaService;
        this.sessaoProperties = sessaoProperties;
        this.publisher = publisher;
    }

    public SessaoVotacao abrir(Long pautaId, AbrirSessaoRequest request) {
        Pauta pauta = pautaService.buscarPorId(pautaId);

        if (sessaoRepository.existsByPautaId(pautaId)) {
            throw new SessaoJaExisteException(pautaId);
        }

        int duracaoSegundos = request.duracaoSegundos() != null
                ? request.duracaoSegundos()
                : sessaoProperties.duracaoPadraoSegundos();

        Instant agora = Instant.now();
        SessaoVotacao sessao = SessaoVotacao.builder()
                .pauta(pauta)
                .abertaEm(agora)
                .fechaEm(agora.plusSeconds(duracaoSegundos))
                .duracaoSegundos(duracaoSegundos)
                .status(StatusSessao.ABERTA)
                .build();

        return sessaoRepository.save(sessao);
    }

    @Transactional(readOnly = true)
    public SessaoVotacao buscarPorId(Long id) {
        return sessaoRepository.findById(id)
                .orElseThrow(() -> new SessaoNaoEncontradaException(id));
    }

    @Transactional(readOnly = true)
    public ResultadoResponse calcularResultado(Long sessaoId) {
        SessaoVotacao sessao = buscarPorId(sessaoId);

        long totalSim;
        long totalNao;
        if (sessao.getStatus() == StatusSessao.FECHADA) {
            totalSim = sessao.getTotalVotosSim();
            totalNao = sessao.getTotalVotosNao();
        } else {
            totalSim = votoRepository.countBySessaoIdAndOpcao(sessaoId, com.tivit.votacao.domain.OpcaoVoto.SIM);
            totalNao = votoRepository.countBySessaoIdAndOpcao(sessaoId, com.tivit.votacao.domain.OpcaoVoto.NAO);
        }

        return new ResultadoResponse(
                sessao.getId(),
                sessao.getPauta().getId(),
                sessao.getPauta().getTitulo(),
                sessao.getStatus(),
                totalSim,
                totalNao,
                totalSim + totalNao,
                ResultadoVotacao.apurar(totalSim, totalNao)
        );
    }

    /**
     * Fecha e apura o resultado das sessoes cujo prazo ja expirou. Chamado
     * periodicamente pelo scheduler (ver {@link com.tivit.votacao.scheduler.FechamentoSessaoScheduler}).
     * Cada sessao e fechada em sua propria transacao para que uma falha isolada
     * (ex.: conflito de versao otimista com outra instancia da aplicacao) nao
     * impeca o fechamento das demais.
     */
    public void fecharSessoesExpiradas() {
        List<SessaoVotacao> expiradas = sessaoRepository.findByStatusAndFechaEmLessThanEqual(StatusSessao.ABERTA, Instant.now());
        for (SessaoVotacao sessao : expiradas) {
            try {
                fecharSessao(sessao.getId());
            } catch (OptimisticLockingFailureException e) {
                log.debug("Sessao {} ja foi fechada por outra instancia/thread", sessao.getId());
            }
        }
    }

    @Transactional
    public void fecharSessao(Long sessaoId) {
        SessaoVotacao sessao = buscarPorId(sessaoId);
        if (sessao.getStatus() != StatusSessao.ABERTA) {
            return;
        }

        long totalSim = votoRepository.countBySessaoIdAndOpcao(sessaoId, com.tivit.votacao.domain.OpcaoVoto.SIM);
        long totalNao = votoRepository.countBySessaoIdAndOpcao(sessaoId, com.tivit.votacao.domain.OpcaoVoto.NAO);

        sessao.setTotalVotosSim(totalSim);
        sessao.setTotalVotosNao(totalNao);
        sessao.setStatus(StatusSessao.FECHADA);
        sessao.setFechadaEm(Instant.now());
        sessaoRepository.saveAndFlush(sessao);

        log.info("Sessao {} (pauta {}) fechada: {} SIM / {} NAO", sessao.getId(), sessao.getPauta().getId(), totalSim, totalNao);
        publisher.publicar(sessao);
    }
}
