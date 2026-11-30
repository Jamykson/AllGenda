package com.allgenda.aplicacao.allgenda.dto.response;

import java.util.UUID;

// rotulo: como o front mostra a disciplina ("código · nome")
public record DisciplinaResponseDTO(
    UUID id,
    String nome,
    String descricao,
    String codigo,
    String professor,
    String semestre,
    String rotulo
) {}
