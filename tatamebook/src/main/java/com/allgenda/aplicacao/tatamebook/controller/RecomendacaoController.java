package com.allgenda.aplicacao.tatamebook.controller;

import java.util.List;
import java.util.UUID;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.allgenda.aplicacao.tatamebook.dto.response.RecomendacaoResponseDTO;
import com.allgenda.framework.recomendacao.Recomendador;

@RestController
@RequestMapping("/api/turmas")
public class RecomendacaoController {

    private final Recomendador recomendador;

    public RecomendacaoController(Recomendador recomendador) {
        this.recomendador = recomendador;
    }

    // Recomendações para quem está logado. treinoId é opcional: é o treino da página em que a pessoa está.
    @GetMapping("/{turmaId}/recomendacoes")
    public List<RecomendacaoResponseDTO> listar(@PathVariable UUID turmaId, @RequestParam(required = false) UUID treinoId) {
        return recomendador.recomendar(turmaId, treinoId).stream()
                .map(r -> new RecomendacaoResponseDTO(r.texto(), r.acao(), r.encontroId(), r.data(), r.pergunta()))
                .toList();
    }
}
