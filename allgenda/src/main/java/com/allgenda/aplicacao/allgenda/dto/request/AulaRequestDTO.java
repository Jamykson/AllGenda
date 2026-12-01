package com.allgenda.aplicacao.allgenda.dto.request;

import java.time.LocalDate;
import java.util.UUID;

// topico e local são opcionais
public record AulaRequestDTO(
    UUID disciplinaId,
    LocalDate data, 
    String horario, 
    String topico,
    String local
    ) {}
