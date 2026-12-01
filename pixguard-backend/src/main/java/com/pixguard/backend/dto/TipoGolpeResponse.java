package com.pixguard.backend.dto;

import java.util.List;

public record TipoGolpeResponse(
    Long id,
    String slug,
    String nome,
    String categoria,
    String resumo,
    String descricao,
    String icon,
    String nivelPericulosidade,
    List<String> sinais,
    List<String> recomendacoes
) {
}
