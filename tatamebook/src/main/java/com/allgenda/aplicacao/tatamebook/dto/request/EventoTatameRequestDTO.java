package com.allgenda.aplicacao.tatamebook.dto.request;

import com.allgenda.aplicacao.tatamebook.model.TipoEvento;

import java.time.LocalDate;
import java.util.UUID;

// descricao, data e tipo são obrigatórios; local é opcional
public record EventoTatameRequestDTO(
    UUID turmaId,
    String descricao,
    LocalDate data,
    TipoEvento tipo,
    String local
) {}
