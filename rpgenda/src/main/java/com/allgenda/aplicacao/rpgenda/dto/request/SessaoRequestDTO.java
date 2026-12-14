package com.allgenda.aplicacao.rpgenda.dto.request;

import com.allgenda.aplicacao.rpgenda.model.Modalidade;

import java.time.LocalDate;
import java.util.UUID;

// titulo, modalidade e arco são obrigatórios
public record SessaoRequestDTO(
    UUID campanhaId,
    LocalDate data,
    String horario,
    String titulo,
    Modalidade modalidade,
    String arco
) {}
