package com.allgenda.aplicacao.allgenda.dto.request;

import java.time.LocalDate;

// Edição parcial: data, horário e cancelada nulos não mudam. topico e local: nulo não muda e texto em branco
// limpa o campo (a aula fica sem tópico ou sem local). "cancelada" marca ou desmarca o cancelamento da aula.
public record AulaUpdateDTO(
    LocalDate data,
    String horario,
    String topico,
    String local,
    Boolean cancelada
    ) {}
