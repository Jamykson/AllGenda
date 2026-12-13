package com.allgenda.framework.dto.response;

import com.allgenda.framework.model.VisibilidadeAnotacao;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;
import java.util.List;

public record AnotacaoResponseDTO(
    UUID id,
    String titulo, // null quando a anotação não tem título
    String conteudo, // null quando a anotação só tem título
    LocalDateTime dataCriacao,
    UUID autorId, // o front compara com o id do usuário logado para saber se a anotação é dele
    String autorNome,
    List<String> tags,
    String grupoNome,
    UUID encontroId,
    LocalDate encontroData,
    String encontroResumo,
    List<ImagemAnotacaoResponseDTO> imagens,
    VisibilidadeAnotacao visibilidade // PRIVADA: só o autor a vê
) {}