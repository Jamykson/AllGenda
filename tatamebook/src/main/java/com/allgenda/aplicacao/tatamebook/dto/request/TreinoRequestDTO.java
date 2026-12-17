package com.allgenda.aplicacao.tatamebook.dto.request;

import com.allgenda.aplicacao.tatamebook.model.TipoTreino;

import java.time.LocalDate;
import java.util.UUID;

// data e horario são obrigatórios; tema (vazio: "Treino"), tipo e local são opcionais
public record TreinoRequestDTO(
    UUID turmaId,
    LocalDate data,
    String horario,
    String tema,
    TipoTreino tipo,
    String local
) {}
