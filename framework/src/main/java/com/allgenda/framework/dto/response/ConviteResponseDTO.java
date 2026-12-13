package com.allgenda.framework.dto.response;

import java.util.UUID;

import com.allgenda.framework.model.StatusParticipacao;

public record ConviteResponseDTO(
    UUID id,
    UUID grupoId,
    String grupoNome,
    UUID usuarioId,
    String usuarioNome,
    String papel, // nome do papel: "MEMBRO" para convites
    StatusParticipacao status
) {}
