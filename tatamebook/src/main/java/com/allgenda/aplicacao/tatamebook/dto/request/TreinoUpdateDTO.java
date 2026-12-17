package com.allgenda.aplicacao.tatamebook.dto.request;

import com.allgenda.aplicacao.tatamebook.model.TipoTreino;

import java.time.LocalDate;

// Edição parcial: o que vier nulo não muda. tema em branco volta ao padrão ("Treino") e local em branco limpa o
// local. "cancelada" marca ou desmarca o cancelamento.
public record TreinoUpdateDTO(
    LocalDate data,
    String horario,
    String tema,
    TipoTreino tipo,
    String local,
    Boolean cancelada
) {}
