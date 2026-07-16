package com.tivit.votacao.service;

import com.tivit.votacao.domain.Pauta;
import com.tivit.votacao.dto.CriarPautaRequest;
import com.tivit.votacao.exception.PautaNaoEncontradaException;
import com.tivit.votacao.repository.PautaRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PautaServiceTest {

    @Mock
    private PautaRepository pautaRepository;

    private PautaService pautaService;

    @org.junit.jupiter.api.BeforeEach
    void setUp() {
        pautaService = new PautaService(pautaRepository);
    }

    @Test
    void deveCriarPautaComTituloEDescricao() {
        when(pautaRepository.save(any(Pauta.class))).thenAnswer(inv -> {
            Pauta p = inv.getArgument(0);
            p.setId(1L);
            return p;
        });

        Pauta criada = pautaService.criar(new CriarPautaRequest("Reforma do estatuto", "Discussao sobre..."));

        ArgumentCaptor<Pauta> captor = ArgumentCaptor.forClass(Pauta.class);
        verify(pautaRepository).save(captor.capture());

        assertThat(criada.getId()).isEqualTo(1L);
        assertThat(captor.getValue().getTitulo()).isEqualTo("Reforma do estatuto");
        assertThat(captor.getValue().getCriadaEm()).isNotNull();
    }

    @Test
    void deveLancarExcecaoQuandoPautaNaoExiste() {
        when(pautaRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> pautaService.buscarPorId(99L))
                .isInstanceOf(PautaNaoEncontradaException.class);
    }

    @Test
    void deveRetornarPautaQuandoExiste() {
        Pauta pauta = Pauta.builder().id(5L).titulo("Pauta X").build();
        when(pautaRepository.findById(5L)).thenReturn(Optional.of(pauta));

        Pauta encontrada = pautaService.buscarPorId(5L);

        assertThat(encontrada.getTitulo()).isEqualTo("Pauta X");
    }
}
