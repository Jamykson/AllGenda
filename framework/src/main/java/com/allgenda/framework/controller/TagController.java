package com.allgenda.framework.controller;

import com.allgenda.framework.dto.request.TagUpdateDTO;
import com.allgenda.framework.dto.response.TagResponseDTO;
import com.allgenda.framework.mapper.TagMapper;
import com.allgenda.framework.service.TagService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

// Tags são do grupo. Criar uma tag acontece ao atribuí-la a uma anotação (POST /api/anotacoes/{id}/tags).
@RestController
@RequestMapping("/api/tags")
public class TagController {

    private final TagService service;
    private final TagMapper mapper;

    public TagController(TagService service, TagMapper mapper) {
        this.service = service;
        this.mapper = mapper;
    }

    // ?grupoId=: as tags do grupo; sem filtro: as de todos os grupos do usuário
    @GetMapping
    public List<TagResponseDTO> listar(@RequestParam(required = false) UUID grupoId) {
        return mapper.toDtoList(service.listar(grupoId));
    }

    @PatchMapping("/{id}")
    public TagResponseDTO renomear(@PathVariable UUID id, @RequestBody TagUpdateDTO dto) {
        return mapper.toDto(service.renomear(id, dto.nome()));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void excluir(@PathVariable UUID id) {
        service.excluir(id);
    }
}
