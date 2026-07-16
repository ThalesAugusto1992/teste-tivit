package com.tivit.votacao.controller;

import com.tivit.votacao.domain.SessaoVotacao;
import com.tivit.votacao.dto.AbrirSessaoRequest;
import com.tivit.votacao.dto.ResultadoResponse;
import com.tivit.votacao.dto.SessaoResponse;
import com.tivit.votacao.service.SessaoVotacaoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

@RestController
@RequestMapping("/api/v1")
@Tag(name = "Sessoes de votacao", description = "Abertura e consulta de sessoes de votacao")
public class SessaoVotacaoController {

    private final SessaoVotacaoService sessaoVotacaoService;

    public SessaoVotacaoController(SessaoVotacaoService sessaoVotacaoService) {
        this.sessaoVotacaoService = sessaoVotacaoService;
    }

    @PostMapping("/pautas/{pautaId}/sessoes")
    @Operation(summary = "Abre uma sessao de votacao para a pauta (duracao padrao de 60s se nao informada)")
    public ResponseEntity<SessaoResponse> abrir(@PathVariable Long pautaId,
                                                 @Valid @RequestBody(required = false) AbrirSessaoRequest request) {
        AbrirSessaoRequest corpo = request != null ? request : new AbrirSessaoRequest(null);
        SessaoVotacao sessao = sessaoVotacaoService.abrir(pautaId, corpo);
        SessaoResponse response = SessaoResponse.from(sessao);
        return ResponseEntity.created(URI.create("/api/v1/sessoes/" + sessao.getId())).body(response);
    }

    @GetMapping("/sessoes/{sessaoId}")
    @Operation(summary = "Consulta uma sessao de votacao pelo id")
    public SessaoResponse buscar(@PathVariable Long sessaoId) {
        return SessaoResponse.from(sessaoVotacaoService.buscarPorId(sessaoId));
    }

    @GetMapping("/sessoes/{sessaoId}/resultado")
    @Operation(summary = "Contabiliza os votos e retorna o resultado da sessao (parcial se ainda aberta)")
    public ResultadoResponse resultado(@PathVariable Long sessaoId) {
        return sessaoVotacaoService.calcularResultado(sessaoId);
    }
}
