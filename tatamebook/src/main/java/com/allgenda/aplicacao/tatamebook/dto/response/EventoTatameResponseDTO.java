package com.allgenda.aplicacao.tatamebook.dto.response;

import com.allgenda.aplicacao.tatamebook.model.TipoEvento;

import java.time.LocalDate;
import java.util.UUID;

public record EventoTatameResponseDTO(
    UUID id,
    String descricao,
    LocalDate data,
    TipoEvento tipo,
    UUID turmaId,
    String turmaNome,
    String local
) {}
