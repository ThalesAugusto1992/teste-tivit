package com.tivit.votacao.controller;

import com.tivit.votacao.domain.Voto;
import com.tivit.votacao.dto.VotoRequest;
import com.tivit.votacao.dto.VotoResponse;
import com.tivit.votacao.service.VotoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/sessoes/{sessaoId}/votos")
@Tag(name = "Votos", description = "Registro de votos dos associados nas sessoes")
public class VotoController {

    private final VotoService votoService;

    public VotoController(VotoService votoService) {
        this.votoService = votoService;
    }

    @PostMapping
    @Operation(summary = "Registra o voto (SIM/NAO) de um associado em uma sessao aberta")
    public ResponseEntity<VotoResponse> votar(@PathVariable Long sessaoId, @Valid @RequestBody VotoRequest request) {
        Voto voto = votoService.votar(sessaoId, request);
        return ResponseEntity.status(201).body(VotoResponse.from(voto));
    }
}
