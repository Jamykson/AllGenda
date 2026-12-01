package com.allgenda.framework.controller;

import com.allgenda.framework.dto.response.ParticipanteResponseDTO;
import com.allgenda.framework.service.ParticipanteService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/grupos/{grupoId}/participantes")
public class ParticipanteController {

    private final ParticipanteService service;

    public ParticipanteController(ParticipanteService service) {
        this.service = service;
    }

    @GetMapping
    public List<ParticipanteResponseDTO> listar(@PathVariable UUID grupoId) {
        // o JSON mostra a pessoa, o papel e quantas anotações do grupo ela escreveu
        return service.listar(grupoId).stream()
                .map(participante -> new ParticipanteResponseDTO(
                        participante.participacao().getUsuario().getId(),
                        participante.participacao().getUsuario().getNome(),
                        participante.participacao().getPapel().name(),
                        participante.anotacoesDoGrupo()))
                .toList();
    }

    @DeleteMapping("/{usuarioId}")
    public ResponseEntity<Void> remover(@PathVariable UUID grupoId, @PathVariable UUID usuarioId) {
        service.remover(grupoId, usuarioId);
        return ResponseEntity.noContent().build();
    }
}
