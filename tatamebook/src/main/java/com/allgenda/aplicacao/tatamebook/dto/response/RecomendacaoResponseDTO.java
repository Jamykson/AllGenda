package com.allgenda.aplicacao.tatamebook.dto.response;

import java.time.LocalDate;
import java.util.UUID;

import com.allgenda.framework.recomendacao.AcaoSugerida;

// texto: a frase mostrada; acao: o que o front faz ao clicar; encontroId, data e pergunta só vêm quando a ação usa.
public record RecomendacaoResponseDTO(
    String texto,
    AcaoSugerida acao,
    UUID encontroId,
    LocalDate data,
    String pergunta
) {}
