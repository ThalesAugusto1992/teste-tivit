package com.tivit.votacao.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tivit.votacao.dto.CriarPautaRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PautaControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void deveCadastrarEConsultarPauta() throws Exception {
        CriarPautaRequest request = new CriarPautaRequest("Aprovar novo estatuto", "Discussao anual");

        String json = objectMapper.writeValueAsString(request);

        String location = mockMvc.perform(post("/api/v1/pautas")
                        .contentType("application/json")
                        .content(json))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.titulo", is("Aprovar novo estatuto")))
                .andReturn().getResponse().getHeader("Location");

        mockMvc.perform(get(location))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.titulo", is("Aprovar novo estatuto")))
                .andExpect(jsonPath("$.descricao", is("Discussao anual")));
    }

    @Test
    void deveRetornar400QuandoTituloEmBranco() throws Exception {
        String json = "{\"titulo\": \"\"}";

        mockMvc.perform(post("/api/v1/pautas")
                        .contentType("application/json")
                        .content(json))
                .andExpect(status().isBadRequest());
    }

    @Test
    void deveRetornar404ParaPautaInexistente() throws Exception {
        mockMvc.perform(get("/api/v1/pautas/{id}", 999999))
                .andExpect(status().isNotFound());
    }
}
