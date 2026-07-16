package com.tivit.votacao.service.impl;

import com.tivit.votacao.config.AssociadoValidacaoProperties;
import com.tivit.votacao.exception.AssociadoNaoPodeVotarException;
import com.tivit.votacao.exception.CpfInvalidoException;
import com.tivit.votacao.exception.ServicoValidacaoIndisponivelException;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class HttpAssociadoValidacaoServiceTest {

    private static final String BASE_URL = "https://user-info.herokuapp.com";
    private static final String CPF = "12345678901";

    private HttpAssociadoValidacaoService criarServico(MockRestServiceServer[] serverHolder, boolean permitirEmCasoDeFalha) {
        RestClient.Builder builder = RestClient.builder().baseUrl(BASE_URL);
        serverHolder[0] = MockRestServiceServer.bindTo(builder).build();
        AssociadoValidacaoProperties props = new AssociadoValidacaoProperties(BASE_URL, true, 3000, permitirEmCasoDeFalha);
        return new HttpAssociadoValidacaoService(builder.build(), props);
    }

    @Test
    void devePermitirVotoQuandoAssociadoAptoAVotar() {
        MockRestServiceServer[] holder = new MockRestServiceServer[1];
        HttpAssociadoValidacaoService service = criarServico(holder, false);
        holder[0].expect(requestTo(BASE_URL + "/users/" + CPF))
                .andRespond(withSuccess("{\"status\":\"ABLE_TO_VOTE\"}", MediaType.APPLICATION_JSON));

        assertThatCode(() -> service.validarPodeVotar(CPF)).doesNotThrowAnyException();
        holder[0].verify();
    }

    @Test
    void deveLancarExcecaoQuandoAssociadoNaoPodeVotar() {
        MockRestServiceServer[] holder = new MockRestServiceServer[1];
        HttpAssociadoValidacaoService service = criarServico(holder, false);
        holder[0].expect(requestTo(BASE_URL + "/users/" + CPF))
                .andRespond(withSuccess("{\"status\":\"UNABLE_TO_VOTE\"}", MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> service.validarPodeVotar(CPF))
                .isInstanceOf(AssociadoNaoPodeVotarException.class);
    }

    @Test
    void deveLancarCpfInvalidoQuandoServicoRetorna404() {
        MockRestServiceServer[] holder = new MockRestServiceServer[1];
        HttpAssociadoValidacaoService service = criarServico(holder, false);
        holder[0].expect(requestTo(BASE_URL + "/users/" + CPF))
                .andRespond(withStatus(org.springframework.http.HttpStatus.NOT_FOUND));

        assertThatThrownBy(() -> service.validarPodeVotar(CPF))
                .isInstanceOf(CpfInvalidoException.class);
    }

    @Test
    void deveBloquearVotoQuandoServicoIndisponivelEFailClosed() {
        MockRestServiceServer[] holder = new MockRestServiceServer[1];
        HttpAssociadoValidacaoService service = criarServico(holder, false);
        holder[0].expect(requestTo(BASE_URL + "/users/" + CPF))
                .andRespond(withStatus(org.springframework.http.HttpStatus.INTERNAL_SERVER_ERROR));

        assertThatThrownBy(() -> service.validarPodeVotar(CPF))
                .isInstanceOf(ServicoValidacaoIndisponivelException.class);
    }

    @Test
    void devePermitirVotoQuandoServicoIndisponivelEFailOpen() {
        MockRestServiceServer[] holder = new MockRestServiceServer[1];
        HttpAssociadoValidacaoService service = criarServico(holder, true);
        holder[0].expect(requestTo(BASE_URL + "/users/" + CPF))
                .andRespond(withStatus(org.springframework.http.HttpStatus.INTERNAL_SERVER_ERROR));

        assertThatCode(() -> service.validarPodeVotar(CPF)).doesNotThrowAnyException();
    }
}
