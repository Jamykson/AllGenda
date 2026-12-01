package com.allgenda.framework.dto.response;

import java.util.UUID;

public record TagResponseDTO(
    UUID id,
    String nome,
    UUID grupoId // cada grupo tem as suas tags
) {}
