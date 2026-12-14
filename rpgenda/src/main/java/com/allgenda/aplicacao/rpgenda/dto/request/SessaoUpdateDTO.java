package com.allgenda.aplicacao.rpgenda.dto.request;

import com.allgenda.aplicacao.rpgenda.model.Modalidade;

import java.time.LocalDate;

// Edição parcial: o que vier nulo não muda. titulo e arco são obrigatórios na sessão, então texto em branco
// dá erro 400 (não limpa, ao contrário do tópico da aula). "cancelada" marca ou desmarca o cancelamento.
public record SessaoUpdateDTO(
    LocalDate data,
    String horario,
    String titulo,
    Modalidade modalidade,
    String arco,
    Boolean cancelada
) {}
