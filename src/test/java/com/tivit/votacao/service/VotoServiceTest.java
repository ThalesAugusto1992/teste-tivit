package com.tivit.votacao.service;

import com.tivit.votacao.domain.OpcaoVoto;
import com.tivit.votacao.domain.Pauta;
import com.tivit.votacao.domain.SessaoVotacao;
import com.tivit.votacao.domain.StatusSessao;
import com.tivit.votacao.domain.Voto;
import com.tivit.votacao.dto.VotoRequest;
import com.tivit.votacao.exception.AssociadoNaoPodeVotarException;
import com.tivit.votacao.exception.SessaoFechadaException;
import com.tivit.votacao.exception.VotoDuplicadoException;
import com.tivit.votacao.repository.VotoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class VotoServiceTest {

    private static final String CPF = "12345678901";

    @Mock
    private VotoRepository votoRepository;
    @Mock
    private SessaoVotacaoService sessaoVotacaoService;
    @Mock
    private AssociadoValidacaoService associadoValidacaoService;

    private VotoService votoService;

    @BeforeEach
    void setUp() {
        votoService = new VotoService(votoRepository, sessaoVotacaoService, associadoValidacaoService);
    }

    private SessaoVotacao sessaoAberta() {
        Pauta pauta = Pauta.builder().id(1L).titulo("Pauta").build();
        return SessaoVotacao.builder()
                .id(10L).pauta(pauta).status(StatusSessao.ABERTA)
                .abertaEm(Instant.now()).fechaEm(Instant.now().plusSeconds(60)).build();
    }

    @Test
    void deveRegistrarVotoValido() {
        SessaoVotacao sessao = sessaoAberta();
        when(sessaoVotacaoService.buscarPorId(10L)).thenReturn(sessao);
        when(votoRepository.existsBySessaoIdAndAssociadoId(10L, CPF)).thenReturn(false);
        when(votoRepository.save(any(Voto.class))).thenAnswer(inv -> {
            Voto v = inv.getArgument(0);
            v.setId(1L);
            return v;
        });

        Voto voto = votoService.votar(10L, new VotoRequest(CPF, OpcaoVoto.SIM));

        assertThat(voto.getId()).isEqualTo(1L);
        assertThat(voto.getOpcao()).isEqualTo(OpcaoVoto.SIM);
        verify(associadoValidacaoService).validarPodeVotar(CPF);
    }

    @Test
    void deveRecusarVotoEmSessaoFechada() {
        SessaoVotacao sessao = sessaoAberta();
        sessao.setStatus(StatusSessao.FECHADA);
        when(sessaoVotacaoService.buscarPorId(10L)).thenReturn(sessao);

        assertThatThrownBy(() -> votoService.votar(10L, new VotoRequest(CPF, OpcaoVoto.SIM)))
                .isInstanceOf(SessaoFechadaException.class);

        verify(votoRepository, never()).save(any());
    }

    @Test
    void deveRecusarVotoEmSessaoExpiradaMesmoSeStatusAindaAberta() {
        Pauta pauta = Pauta.builder().id(1L).titulo("Pauta").build();
        SessaoVotacao sessao = SessaoVotacao.builder()
                .id(10L).pauta(pauta).status(StatusSessao.ABERTA)
                .abertaEm(Instant.now().minusSeconds(120)).fechaEm(Instant.now().minusSeconds(1)).build();
        when(sessaoVotacaoService.buscarPorId(10L)).thenReturn(sessao);

        assertThatThrownBy(() -> votoService.votar(10L, new VotoRequest(CPF, OpcaoVoto.SIM)))
                .isInstanceOf(SessaoFechadaException.class);
    }

    @Test
    void deveRecusarVotoDuplicado() {
        SessaoVotacao sessao = sessaoAberta();
        when(sessaoVotacaoService.buscarPorId(10L)).thenReturn(sessao);
        when(votoRepository.existsBySessaoIdAndAssociadoId(10L, CPF)).thenReturn(true);

        assertThatThrownBy(() -> votoService.votar(10L, new VotoRequest(CPF, OpcaoVoto.SIM)))
                .isInstanceOf(VotoDuplicadoException.class);

        verify(votoRepository, never()).save(any());
        verify(associadoValidacaoService, never()).validarPodeVotar(anyString());
    }

    @Test
    void deveConverterViolacaoDeConstraintEmVotoDuplicado() {
        SessaoVotacao sessao = sessaoAberta();
        when(sessaoVotacaoService.buscarPorId(10L)).thenReturn(sessao);
        when(votoRepository.existsBySessaoIdAndAssociadoId(10L, CPF)).thenReturn(false);
        when(votoRepository.save(any(Voto.class))).thenThrow(new DataIntegrityViolationException("uk violation"));

        assertThatThrownBy(() -> votoService.votar(10L, new VotoRequest(CPF, OpcaoVoto.SIM)))
                .isInstanceOf(VotoDuplicadoException.class);
    }

    @Test
    void deveRecusarVotoQuandoAssociadoNaoPodeVotar() {
        SessaoVotacao sessao = sessaoAberta();
        when(sessaoVotacaoService.buscarPorId(10L)).thenReturn(sessao);
        when(votoRepository.existsBySessaoIdAndAssociadoId(10L, CPF)).thenReturn(false);
        doThrow(new AssociadoNaoPodeVotarException(CPF)).when(associadoValidacaoService).validarPodeVotar(CPF);

        assertThatThrownBy(() -> votoService.votar(10L, new VotoRequest(CPF, OpcaoVoto.SIM)))
                .isInstanceOf(AssociadoNaoPodeVotarException.class);

        verify(votoRepository, never()).save(any());
    }
}
