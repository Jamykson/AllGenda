package com.allgenda.framework.dto.request;

import com.allgenda.framework.model.VisibilidadeAnotacao;

import java.util.UUID;
import java.util.List;

public record AnotacaoRequestDTO(
    UUID encontroId,
    String titulo, // opcional, mas é preciso informar o título ou o conteúdo
    String conteudo,
    List<String> tags,
    VisibilidadeAnotacao visibilidade // opcional: ausente = GRUPO
) {}

