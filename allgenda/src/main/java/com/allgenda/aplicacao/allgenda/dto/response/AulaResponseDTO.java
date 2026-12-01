package com.allgenda.aplicacao.allgenda.dto.response;

import java.time.LocalDate;
import java.util.UUID;

// topico e local podem ser nulos; resumo é o texto que o núcleo mostra para o encontro (o tópico, ou "")
// anotacoes: quantas anotações do grupo a aula tem (as privadas não entram); o front usa para avisar antes de excluir

public record AulaResponseDTO(
    UUID id, 
    LocalDate data, 
    String horario, 
    String topico,
    String local,
    String resumo,
    UUID disciplinaId,
    String disciplinaNome,
    boolean cancelada,
    long anotacoes
    ) {}