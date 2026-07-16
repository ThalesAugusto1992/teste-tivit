package com.tivit.votacao.service.impl;

import com.tivit.votacao.config.AssociadoValidacaoProperties;
import com.tivit.votacao.exception.AssociadoNaoPodeVotarException;
import com.tivit.votacao.exception.CpfInvalidoException;
import com.tivit.votacao.exception.ServicoValidacaoIndisponivelException;
import com.tivit.votacao.service.AssociadoValidacaoService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Service
public class HttpAssociadoValidacaoService implements AssociadoValidacaoService {

    private static final Logger log = LoggerFactory.getLogger(HttpAssociadoValidacaoService.class);
    private static final String STATUS_UNABLE_TO_VOTE = "UNABLE_TO_VOTE";

    private final RestClient restClient;
    private final AssociadoValidacaoProperties properties;

    public HttpAssociadoValidacaoService(RestClient associadoValidacaoRestClient, AssociadoValidacaoProperties properties) {
        this.restClient = associadoValidacaoRestClient;
        this.properties = properties;
    }

    @Override
    public void validarPodeVotar(String cpf) {
        if (!properties.habilitado()) {
            log.debug("Validacao de associado desabilitada; permitindo voto do CPF {}", mask(cpf));
            return;
        }

        try {
            UserInfoResponse resposta = restClient.get()
                    .uri("/users/{cpf}", cpf)
                    .retrieve()
                    .body(UserInfoResponse.class);

            if (resposta == null || STATUS_UNABLE_TO_VOTE.equals(resposta.status())) {
                throw new AssociadoNaoPodeVotarException(cpf);
            }
            log.debug("CPF {} apto a votar: {}", mask(cpf), resposta.status());

        } catch (HttpClientErrorException.NotFound e) {
            throw new CpfInvalidoException(cpf);
        } catch (RestClientException e) {
            log.warn("Falha ao consultar servico de validacao de associado para CPF {}: {}", mask(cpf), e.getMessage());
            if (!properties.permitirEmCasoDeFalha()) {
                throw new ServicoValidacaoIndisponivelException(cpf, e);
            }
        }
    }

    private static String mask(String cpf) {
        if (cpf == null || cpf.length() < 4) {
            return "***";
        }
        return "***" + cpf.substring(cpf.length() - 4);
    }

    private record UserInfoResponse(String status) {
    }
}
