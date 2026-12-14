package com.allgenda.aplicacao.rpgenda.controller;

import java.util.List;
import java.util.UUID;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.allgenda.aplicacao.rpgenda.dto.response.RecomendacaoResponseDTO;
import com.allgenda.framework.recomendacao.Recomendador;

@RestController
@RequestMapping("/api/campanhas")
public class RecomendacaoController {

    private final Recomendador recomendador;

    public RecomendacaoController(Recomendador recomendador) {
        this.recomendador = recomendador;
    }

    // Recomendações para quem está logado. sessaoId é opcional: é a sessão da página em que a pessoa está.
    @GetMapping("/{campanhaId}/recomendacoes")
    public List<RecomendacaoResponseDTO> listar(@PathVariable UUID campanhaId, @RequestParam(required = false) UUID sessaoId) {
        return recomendador.recomendar(campanhaId, sessaoId).stream()
                .map(r -> new RecomendacaoResponseDTO(r.texto(), r.acao(), r.encontroId(), r.data(), r.pergunta()))
                .toList();
    }
}
