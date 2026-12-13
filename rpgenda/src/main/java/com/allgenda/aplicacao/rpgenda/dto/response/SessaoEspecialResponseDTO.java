package com.allgenda.aplicacao.rpgenda.dto.response;

import com.allgenda.aplicacao.rpgenda.model.TipoSessaoEspecial;

import java.time.LocalDate;
import java.util.UUID;

public record SessaoEspecialResponseDTO(
    UUID id,
    String descricao,
    LocalDate data,
    TipoSessaoEspecial tipo,
    UUID campanhaId,
    String campanhaNome,
    Integer duracaoEstimadaHoras
) {}
