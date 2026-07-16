package com.tivit.votacao.service;

import com.tivit.votacao.config.SessaoProperties;
import com.tivit.votacao.domain.OpcaoVoto;
import com.tivit.votacao.domain.Pauta;
import com.tivit.votacao.domain.SessaoVotacao;
import com.tivit.votacao.domain.StatusSessao;
import com.tivit.votacao.dto.AbrirSessaoRequest;
import com.tivit.votacao.dto.ResultadoResponse;
import com.tivit.votacao.exception.SessaoJaExisteException;
import com.tivit.votacao.exception.SessaoNaoEncontradaException;
import com.tivit.votacao.messaging.ResultadoVotacaoPublisher;
import com.tivit.votacao.repository.SessaoVotacaoRepository;
import com.tivit.votacao.repository.VotoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SessaoVotacaoServiceTest {

    @Mock
    private SessaoVotacaoRepository sessaoRepository;
    @Mock
    private VotoRepository votoRepository;
    @Mock
    private PautaService pautaService;
    @Mock
    private ResultadoVotacaoPublisher publisher;

    private SessaoVotacaoService service;

    @BeforeEach
    void setUp() {
        service = new SessaoVotacaoService(sessaoRepository, votoRepository, pautaService,
                new SessaoProperties(60), publisher);
    }

    @Test
    void deveAbrirSessaoComDuracaoPadraoQuandoNaoInformada() {
        Pauta pauta = Pauta.builder().id(1L).titulo("Pauta").build();
        when(pautaService.buscarPorId(1L)).thenReturn(pauta);
        when(sessaoRepository.existsByPautaId(1L)).thenReturn(false);
        when(sessaoRepository.save(any(SessaoVotacao.class))).thenAnswer(inv -> inv.getArgument(0));

        SessaoVotacao sessao = service.abrir(1L, new AbrirSessaoRequest(null));

        assertThat(sessao.getDuracaoSegundos()).isEqualTo(60);
        assertThat(sessao.getStatus()).isEqualTo(StatusSessao.ABERTA);
        assertThat(sessao.getFechaEm()).isAfter(sessao.getAbertaEm());
    }

    @Test
    void deveAbrirSessaoComDuracaoCustomizada() {
        Pauta pauta = Pauta.builder().id(1L).titulo("Pauta").build();
        when(pautaService.buscarPorId(1L)).thenReturn(pauta);
        when(sessaoRepository.existsByPautaId(1L)).thenReturn(false);
        when(sessaoRepository.save(any(SessaoVotacao.class))).thenAnswer(inv -> inv.getArgument(0));

        SessaoVotacao sessao = service.abrir(1L, new AbrirSessaoRequest(120));

        assertThat(sessao.getDuracaoSegundos()).isEqualTo(120);
    }

    @Test
    void deveRecusarAbrirSessaoQuandoJaExisteParaAPauta() {
        Pauta pauta = Pauta.builder().id(1L).titulo("Pauta").build();
        when(pautaService.buscarPorId(1L)).thenReturn(pauta);
        when(sessaoRepository.existsByPautaId(1L)).thenReturn(true);

        assertThatThrownBy(() -> service.abrir(1L, new AbrirSessaoRequest(null)))
                .isInstanceOf(SessaoJaExisteException.class);
    }

    @Test
    void deveLancarExcecaoQuandoSessaoNaoExiste() {
        when(sessaoRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.buscarPorId(1L)).isInstanceOf(SessaoNaoEncontradaException.class);
    }

    @Test
    void deveCalcularResultadoParcialQuandoSessaoAberta() {
        Pauta pauta = Pauta.builder().id(1L).titulo("Pauta").build();
        SessaoVotacao sessao = SessaoVotacao.builder()
                .id(10L).pauta(pauta).status(StatusSessao.ABERTA)
                .abertaEm(Instant.now()).fechaEm(Instant.now().plusSeconds(60)).build();
        when(sessaoRepository.findById(10L)).thenReturn(Optional.of(sessao));
        when(votoRepository.countBySessaoIdAndOpcao(10L, OpcaoVoto.SIM)).thenReturn(3L);
        when(votoRepository.countBySessaoIdAndOpcao(10L, OpcaoVoto.NAO)).thenReturn(1L);

        ResultadoResponse resultado = service.calcularResultado(10L);

        assertThat(resultado.totalVotosSim()).isEqualTo(3L);
        assertThat(resultado.totalVotosNao()).isEqualTo(1L);
        assertThat(resultado.totalVotos()).isEqualTo(4L);
    }

    @Test
    void deveUsarTotalArmazenadoQuandoSessaoJaFechada() {
        Pauta pauta = Pauta.builder().id(1L).titulo("Pauta").build();
        SessaoVotacao sessao = SessaoVotacao.builder()
                .id(10L).pauta(pauta).status(StatusSessao.FECHADA)
                .totalVotosSim(7L).totalVotosNao(2L).build();
        when(sessaoRepository.findById(10L)).thenReturn(Optional.of(sessao));

        ResultadoResponse resultado = service.calcularResultado(10L);

        assertThat(resultado.totalVotosSim()).isEqualTo(7L);
        assertThat(resultado.totalVotosNao()).isEqualTo(2L);
        verify(votoRepository, never()).countBySessaoIdAndOpcao(any(), any());
    }

    @Test
    void deveFecharSessaoEPublicarResultado() {
        Pauta pauta = Pauta.builder().id(1L).titulo("Pauta").build();
        SessaoVotacao sessao = SessaoVotacao.builder()
                .id(10L).pauta(pauta).status(StatusSessao.ABERTA)
                .abertaEm(Instant.now().minusSeconds(120)).fechaEm(Instant.now().minusSeconds(1)).build();
        when(sessaoRepository.findById(10L)).thenReturn(Optional.of(sessao));
        when(votoRepository.countBySessaoIdAndOpcao(10L, OpcaoVoto.SIM)).thenReturn(5L);
        when(votoRepository.countBySessaoIdAndOpcao(10L, OpcaoVoto.NAO)).thenReturn(2L);
        when(sessaoRepository.saveAndFlush(any(SessaoVotacao.class))).thenAnswer(inv -> inv.getArgument(0));

        service.fecharSessao(10L);

        ArgumentCaptor<SessaoVotacao> captor = ArgumentCaptor.forClass(SessaoVotacao.class);
        verify(sessaoRepository).saveAndFlush(captor.capture());
        assertThat(captor.getValue().getStatus()).isEqualTo(StatusSessao.FECHADA);
        assertThat(captor.getValue().getTotalVotosSim()).isEqualTo(5L);
        assertThat(captor.getValue().getTotalVotosNao()).isEqualTo(2L);

        verify(publisher, times(1)).publicar(any(SessaoVotacao.class));
    }

    @Test
    void naoDeveReprocessarSessaoJaFechada() {
        Pauta pauta = Pauta.builder().id(1L).titulo("Pauta").build();
        SessaoVotacao sessao = SessaoVotacao.builder().id(10L).pauta(pauta).status(StatusSessao.FECHADA).build();
        when(sessaoRepository.findById(10L)).thenReturn(Optional.of(sessao));

        service.fecharSessao(10L);

        verify(sessaoRepository, never()).saveAndFlush(any());
        verify(publisher, never()).publicar(any());
    }

    @Test
    void deveFecharTodasAsSessoesExpiradas() {
        Pauta pauta = Pauta.builder().id(1L).titulo("Pauta").build();
        SessaoVotacao expirada1 = SessaoVotacao.builder()
                .id(10L).pauta(pauta).status(StatusSessao.ABERTA)
                .fechaEm(Instant.now().minusSeconds(1)).build();
        SessaoVotacao expirada2 = SessaoVotacao.builder()
                .id(11L).pauta(pauta).status(StatusSessao.ABERTA)
                .fechaEm(Instant.now().minusSeconds(1)).build();

        when(sessaoRepository.findByStatusAndFechaEmLessThanEqual(eq(StatusSessao.ABERTA), any(Instant.class)))
                .thenReturn(List.of(expirada1, expirada2));
        when(sessaoRepository.findById(10L)).thenReturn(Optional.of(expirada1));
        when(sessaoRepository.findById(11L)).thenReturn(Optional.of(expirada2));
        when(sessaoRepository.saveAndFlush(any(SessaoVotacao.class))).thenAnswer(inv -> inv.getArgument(0));

        service.fecharSessoesExpiradas();

        verify(sessaoRepository, times(2)).saveAndFlush(any(SessaoVotacao.class));
        verify(publisher, times(2)).publicar(any(SessaoVotacao.class));
    }
}
