package com.allgenda.aplicacao.rpgenda.dto.response;

import java.util.UUID;

// rotulo: como o front mostra a campanha (o nome)
public record CampanhaResponseDTO(
    UUID id,
    String nome,
    String descricao,
    String sistema,
    String tema,
    String rotulo
) {}
