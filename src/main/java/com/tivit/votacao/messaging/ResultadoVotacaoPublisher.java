package com.tivit.votacao.messaging;

import com.tivit.votacao.config.MensageriaProperties;
import com.tivit.votacao.domain.SessaoVotacao;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

@Component
public class ResultadoVotacaoPublisher {

    private static final Logger log = LoggerFactory.getLogger(ResultadoVotacaoPublisher.class);

    private final RabbitTemplate rabbitTemplate;
    private final MensageriaProperties properties;

    public ResultadoVotacaoPublisher(RabbitTemplate rabbitTemplate, MensageriaProperties properties) {
        this.rabbitTemplate = rabbitTemplate;
        this.properties = properties;
    }

    public void publicar(SessaoVotacao sessao) {
        ResultadoVotacaoMessage mensagem = new ResultadoVotacaoMessage(
                sessao.getId(),
                sessao.getPauta().getId(),
                sessao.getPauta().getTitulo(),
                sessao.getTotalVotosSim(),
                sessao.getTotalVotosNao(),
                com.tivit.votacao.domain.ResultadoVotacao.apurar(sessao.getTotalVotosSim(), sessao.getTotalVotosNao()),
                sessao.getFechadaEm()
        );

        try {
            rabbitTemplate.convertAndSend(properties.exchange(), properties.routingKey(), mensagem);
            log.info("Resultado da sessao {} publicado na fila (pauta {}): {}",
                    sessao.getId(), sessao.getPauta().getId(), mensagem.resultado());
        } catch (Exception e) {
            log.error("Falha ao publicar resultado da sessao {} na fila de mensageria", sessao.getId(), e);
        }
    }
}
