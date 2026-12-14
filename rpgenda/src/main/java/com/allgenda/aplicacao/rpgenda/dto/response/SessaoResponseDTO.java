package com.allgenda.aplicacao.rpgenda.dto.response;

import com.allgenda.aplicacao.rpgenda.model.Modalidade;

import java.time.LocalDate;
import java.util.UUID;

// resumo é o texto que o núcleo mostra para o encontro ("título · arco")
// anotacoes: quantas anotações do grupo a sessão tem (as privadas não entram); o front usa para avisar antes de excluir
public record SessaoResponseDTO(
    UUID id,
    LocalDate data,
    String horario,
    String titulo,
    Modalidade modalidade,
    String arco,
    String resumo,
    UUID campanhaId,
    String campanhaNome,
    boolean cancelada,
    long anotacoes
) {}
