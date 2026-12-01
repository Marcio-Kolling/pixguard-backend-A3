package com.pixguard.backend.service;

import java.util.List;

import com.pixguard.backend.dto.TipoGolpeResponse;
import com.pixguard.backend.entity.TextoOrdenado;
import com.pixguard.backend.entity.TipoGolpe;
import com.pixguard.backend.repository.TipoGolpeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TipoGolpeService {

    private final TipoGolpeRepository repository;

    public TipoGolpeService(TipoGolpeRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public List<TipoGolpeResponse> listarAtivos() {
        return repository.findAllByAtivoTrueOrderByIdAsc().stream()
            .map(this::toResponse)
            .toList();
    }

    private TipoGolpeResponse toResponse(TipoGolpe tipo) {
        return new TipoGolpeResponse(
            tipo.getId(), tipo.getSlug(), tipo.getNome(), tipo.getCategoria(),
            tipo.getResumo(), tipo.getDescricao(), tipo.getIcon(),
            tipo.getNivelPericulosidade() == null ? null : tipo.getNivelPericulosidade().name(),
            tipo.getSinais().stream().map(TextoOrdenado::getTexto).toList(),
            tipo.getRecomendacoes().stream().map(TextoOrdenado::getTexto).toList()
        );
    }
}
