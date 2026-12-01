package com.allgenda.aplicacao.allgenda.controller;

import java.util.List;
import java.util.UUID;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.allgenda.aplicacao.allgenda.dto.response.RecomendacaoResponseDTO;
import com.allgenda.framework.recomendacao.Recomendador;

@RestController
@RequestMapping("/api/disciplinas")
public class RecomendacaoController {

    private final Recomendador recomendador;

    public RecomendacaoController(Recomendador recomendador) {
        this.recomendador = recomendador;
    }

    // Recomendações para quem está logado. aulaId é opcional: é a aula da página em que a pessoa está.
    @GetMapping("/{disciplinaId}/recomendacoes")
    public List<RecomendacaoResponseDTO> listar(@PathVariable UUID disciplinaId, @RequestParam(required = false) UUID aulaId) {
        return recomendador.recomendar(disciplinaId, aulaId).stream()
                .map(r -> new RecomendacaoResponseDTO(r.texto(), r.acao(), r.encontroId(), r.data(), r.pergunta()))
                .toList();
    }
}
