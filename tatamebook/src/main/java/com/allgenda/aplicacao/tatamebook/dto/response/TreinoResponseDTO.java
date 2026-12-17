package com.allgenda.aplicacao.tatamebook.dto.response;

import com.allgenda.aplicacao.tatamebook.model.TipoTreino;

import java.time.LocalDate;
import java.util.UUID;

// resumo é o texto que o núcleo mostra para o encontro ("Sparring · Passagem de guarda")
// anotacoes: quantas anotações do grupo o treino tem (as privadas não entram); o front usa para avisar antes de excluir
public record TreinoResponseDTO(
    UUID id,
    LocalDate data,
    String horario,
    String tema,
    TipoTreino tipo,
    String local,
    String resumo,
    UUID turmaId,
    String turmaNome,
    boolean cancelada,
    long anotacoes
) {}
