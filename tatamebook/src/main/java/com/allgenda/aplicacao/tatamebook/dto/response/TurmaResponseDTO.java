package com.allgenda.aplicacao.tatamebook.dto.response;

import com.allgenda.aplicacao.tatamebook.model.Modalidade;
import com.allgenda.aplicacao.tatamebook.model.Nivel;

import java.util.UUID;

// rotulo: como o front mostra a turma ("Jiu-jitsu · Turma da noite")
public record TurmaResponseDTO(
    UUID id,
    String nome,
    String descricao,
    Modalidade modalidade,
    Nivel nivel,
    Integer semanasPadraoDoAssistente,
    String rotulo
) {}
