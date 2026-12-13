package com.allgenda.framework.dto.response;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import com.allgenda.framework.model.DiaSemana;
import com.allgenda.framework.model.FrequenciaRecorrencia;

public record RecorrenciaResponseDTO(
    UUID grupoId,
    List<DiaSemana> diasSemana,
    String horaInicio,
    String horaFim,
    LocalDate dataInicio,
    LocalDate dataFim,
    FrequenciaRecorrencia frequencia
    ) {}
