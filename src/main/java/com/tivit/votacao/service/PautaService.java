package com.tivit.votacao.service;

import com.tivit.votacao.domain.Pauta;
import com.tivit.votacao.dto.CriarPautaRequest;
import com.tivit.votacao.exception.PautaNaoEncontradaException;
import com.tivit.votacao.repository.PautaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
@Transactional
public class PautaService {

    private final PautaRepository pautaRepository;

    public PautaService(PautaRepository pautaRepository) {
        this.pautaRepository = pautaRepository;
    }

    public Pauta criar(CriarPautaRequest request) {
        Pauta pauta = Pauta.builder()
                .titulo(request.titulo())
                .descricao(request.descricao())
                .criadaEm(Instant.now())
                .build();
        return pautaRepository.save(pauta);
    }

    @Transactional(readOnly = true)
    public Pauta buscarPorId(Long id) {
        return pautaRepository.findById(id)
                .orElseThrow(() -> new PautaNaoEncontradaException(id));
    }

    @Transactional(readOnly = true)
    public Page<Pauta> listar(Pageable pageable) {
        return pautaRepository.findAll(pageable);
    }
}
