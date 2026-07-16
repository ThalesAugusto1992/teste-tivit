package com.tivit.votacao.controller;

import com.tivit.votacao.domain.Pauta;
import com.tivit.votacao.dto.CriarPautaRequest;
import com.tivit.votacao.dto.PautaResponse;
import com.tivit.votacao.service.PautaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

@RestController
@RequestMapping("/api/v1/pautas")
@Tag(name = "Pautas", description = "Cadastro de pautas para votacao")
public class PautaController {

    private final PautaService pautaService;

    public PautaController(PautaService pautaService) {
        this.pautaService = pautaService;
    }

    @PostMapping
    @Operation(summary = "Cadastra uma nova pauta")
    public ResponseEntity<PautaResponse> criar(@Valid @RequestBody CriarPautaRequest request) {
        Pauta pauta = pautaService.criar(request);
        PautaResponse response = PautaResponse.from(pauta);
        return ResponseEntity.created(URI.create("/api/v1/pautas/" + pauta.getId())).body(response);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulta uma pauta pelo id")
    public PautaResponse buscar(@PathVariable Long id) {
        return PautaResponse.from(pautaService.buscarPorId(id));
    }

    @GetMapping
    @Operation(summary = "Lista as pautas cadastradas de forma paginada")
    public Page<PautaResponse> listar(Pageable pageable) {
        return pautaService.listar(pageable).map(PautaResponse::from);
    }
}
