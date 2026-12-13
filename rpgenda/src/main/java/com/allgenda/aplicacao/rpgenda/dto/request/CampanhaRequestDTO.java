package com.allgenda.aplicacao.rpgenda.dto.request;

// nome, sistema e tema são obrigatórios; descricao é opcional
public record CampanhaRequestDTO(
    String nome,
    String descricao,
    String sistema,
    String tema
) {}
