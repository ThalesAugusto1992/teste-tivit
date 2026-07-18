package com.tivit.votacao.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tivit.votacao.dto.AbrirSessaoRequest;
import com.tivit.votacao.dto.CriarPautaRequest;
import com.tivit.votacao.dto.VotoRequest;
import com.tivit.votacao.domain.OpcaoVoto;
import com.tivit.votacao.service.SessaoVotacaoService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class FluxoVotacaoTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private SessaoVotacaoService sessaoVotacaoService;

    private Long criarPauta(String titulo) throws Exception {
        String json = objectMapper.writeValueAsString(new CriarPautaRequest(titulo, "descricao"));
        MvcResult result = mockMvc.perform(post("/api/v1/pautas").contentType("application/json").content(json))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode body = objectMapper.readTree(result.getResponse().getContentAsString());
        return body.get("id").asLong();
    }

    private Long abrirSessao(Long pautaId, Integer duracaoSegundos) throws Exception {
        String json = objectMapper.writeValueAsString(new AbrirSessaoRequest(duracaoSegundos));
        MvcResult result = mockMvc.perform(post("/api/v1/pautas/{id}/sessoes", pautaId)
                        .contentType("application/json").content(json))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode body = objectMapper.readTree(result.getResponse().getContentAsString());
        return body.get("id").asLong();
    }

    @Test
    void deveExecutarFluxoCompletoDeVotacao() throws Exception {
        Long pautaId = criarPauta("Distribuicao de sobras");
        Long sessaoId = abrirSessao(pautaId, 300);

        votar(sessaoId, "85417612154", OpcaoVoto.SIM).andExpect(status().isCreated());
        votar(sessaoId, "18450325862", OpcaoVoto.SIM).andExpect(status().isCreated());
        votar(sessaoId, "38515618214", OpcaoVoto.NAO).andExpect(status().isCreated());

        mockMvc.perform(get("/api/v1/sessoes/{id}/resultado", sessaoId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", org.hamcrest.Matchers.is("ABERTA")))
                .andExpect(jsonPath("$.totalVotosSim", org.hamcrest.Matchers.is(2)))
                .andExpect(jsonPath("$.totalVotosNao", org.hamcrest.Matchers.is(1)));

        votar(sessaoId, "85417612154", OpcaoVoto.NAO).andExpect(status().isConflict());

        sessaoVotacaoService.fecharSessao(sessaoId);

        mockMvc.perform(get("/api/v1/sessoes/{id}/resultado", sessaoId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", org.hamcrest.Matchers.is("FECHADA")))
                .andExpect(jsonPath("$.totalVotosSim", org.hamcrest.Matchers.is(2)))
                .andExpect(jsonPath("$.totalVotosNao", org.hamcrest.Matchers.is(1)))
                .andExpect(jsonPath("$.resultado", org.hamcrest.Matchers.is("APROVADA")));

        votar(sessaoId, "49512230313", OpcaoVoto.SIM).andExpect(status().isUnprocessableEntity());
    }

    @Test
    void deveRecusarAbrirSegundaSessaoParaMesmaPauta() throws Exception {
        Long pautaId = criarPauta("Pauta unica");
        abrirSessao(pautaId, 300);

        String json = objectMapper.writeValueAsString(new AbrirSessaoRequest(null));
        mockMvc.perform(post("/api/v1/pautas/{id}/sessoes", pautaId).contentType("application/json").content(json))
                .andExpect(status().isConflict());
    }

    @Test
    void deveRecusarVotoComCpfInvalido() throws Exception {
        Long pautaId = criarPauta("Pauta CPF invalido");
        Long sessaoId = abrirSessao(pautaId, 300);

        String json = objectMapper.writeValueAsString(new VotoRequest("123", OpcaoVoto.SIM));
        mockMvc.perform(post("/api/v1/sessoes/{id}/votos", sessaoId).contentType("application/json").content(json))
                .andExpect(status().isBadRequest());
    }

    @Test
    void deveAbrirSessaoComDuracaoPadraoDeUmMinutoQuandoNaoInformada() throws Exception {
        Long pautaId = criarPauta("Pauta duracao padrao");
        MvcResult result = mockMvc.perform(post("/api/v1/pautas/{id}/sessoes", pautaId)
                        .contentType("application/json").content("{}"))
                .andExpect(status().isCreated())
                .andReturn();

        JsonNode body = objectMapper.readTree(result.getResponse().getContentAsString());
        long abertaEm = java.time.Instant.parse(body.get("abertaEm").asText()).getEpochSecond();
        long fechaEm = java.time.Instant.parse(body.get("fechaEm").asText()).getEpochSecond();
        assertThat(fechaEm - abertaEm).isEqualTo(60);
    }

    private org.springframework.test.web.servlet.ResultActions votar(Long sessaoId, String associadoId, OpcaoVoto opcao) throws Exception {
        String json = objectMapper.writeValueAsString(new VotoRequest(associadoId, opcao));
        return mockMvc.perform(post("/api/v1/sessoes/{id}/votos", sessaoId).contentType("application/json").content(json));
    }
}
