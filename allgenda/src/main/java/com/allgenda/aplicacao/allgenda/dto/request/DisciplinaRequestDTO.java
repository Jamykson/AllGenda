package com.allgenda.aplicacao.allgenda.dto.request;

// nome, codigo, professor e semestre são obrigatórios; descricao é opcional
public record DisciplinaRequestDTO(
    String nome,
    String descricao,
    String codigo,
    String professor,
    String semestre
) {}
