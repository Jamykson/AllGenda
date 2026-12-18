package com.allgenda.aplicacao.tatamebook.dto.request;

import com.allgenda.aplicacao.tatamebook.model.Modalidade;
import com.allgenda.aplicacao.tatamebook.model.Nivel;

// nome e modalidade são obrigatórios; descricao, nivel e semanasPadraoDoAssistente (1 a 52) são opcionais
public record TurmaRequestDTO(
    String nome,
    String descricao,
    Modalidade modalidade,
    Nivel nivel,
    Integer semanasPadraoDoAssistente
) {}
