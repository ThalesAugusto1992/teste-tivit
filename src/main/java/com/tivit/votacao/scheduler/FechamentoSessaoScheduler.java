package com.tivit.votacao.scheduler;

import com.tivit.votacao.service.SessaoVotacaoService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class FechamentoSessaoScheduler {

    private final SessaoVotacaoService sessaoVotacaoService;

    public FechamentoSessaoScheduler(SessaoVotacaoService sessaoVotacaoService) {
        this.sessaoVotacaoService = sessaoVotacaoService;
    }

    @Scheduled(fixedDelayString = "${votacao.scheduler.fechamento-fixed-delay-ms}")
    public void fecharSessoesExpiradas() {
        sessaoVotacaoService.fecharSessoesExpiradas();
    }
}
