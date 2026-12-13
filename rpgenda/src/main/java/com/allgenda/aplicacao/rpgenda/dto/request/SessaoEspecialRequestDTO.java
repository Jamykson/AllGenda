package com.allgenda.aplicacao.rpgenda.dto.request;

import com.allgenda.aplicacao.rpgenda.model.TipoSessaoEspecial;

import java.time.LocalDate;
import java.util.UUID;

// tipo é obrigatório; duracaoEstimadaHoras é opcional (1 a 24)
public record SessaoEspecialRequestDTO(
    UUID campanhaId,
    String descricao,
    LocalDate data,
    TipoSessaoEspecial tipo,
    Integer duracaoEstimadaHoras
) {}
