package com.allgenda.aplicacao.allgenda.controller;

import com.allgenda.aplicacao.allgenda.dto.request.AulaRequestDTO;
import com.allgenda.aplicacao.allgenda.dto.request.AulaUpdateDTO;
import com.allgenda.aplicacao.allgenda.dto.response.AulaResponseDTO;
import com.allgenda.aplicacao.allgenda.mapper.AulaMapper;
import com.allgenda.aplicacao.allgenda.model.Aula;
import com.allgenda.framework.service.AtualizacaoDeEncontro;
import com.allgenda.framework.service.EncontroService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/aulas")
public class AulaController {

    private final EncontroService service;
    private final AulaMapper mapper;

    public AulaController(EncontroService service, AulaMapper mapper) {
        this.service = service;
        this.mapper = mapper;
    }

    @PostMapping
    public ResponseEntity<AulaResponseDTO> cadastrar(@RequestBody AulaRequestDTO dto) {
        Aula aula = new Aula();
        aula.setData(dto.data());
        aula.setHorario(dto.horario());
        aula.setTopico(dto.topico());
        AulaResponseDTO criada = mapper.toDto(service.criar(aula, dto.disciplinaId()));
        return ResponseEntity.status(HttpStatus.CREATED).body(criada);
    }

    @GetMapping
    public List<AulaResponseDTO> listarPorDisciplina(@RequestParam UUID disciplinaId) {
        return mapper.toDtoList(service.listarPorGrupo(disciplinaId));
    }

    @GetMapping("/{id}")
    public AulaResponseDTO buscarPorId(@PathVariable UUID id) {
        return mapper.toDto(service.buscarPorId(id));
    }

    @PatchMapping("/{id}")
    public AulaResponseDTO atualizar(@PathVariable UUID id, @RequestBody AulaUpdateDTO dto) {
        AtualizacaoDeEncontro atualizacao = dto == null ? null
                : new AtualizacaoDeEncontro(dto.data(), dto.horario(), dto.topico(), dto.cancelada());
        return mapper.toDto(service.atualizar(id, atualizacao));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> excluir(@PathVariable UUID id) {
        service.excluir(id);
        return ResponseEntity.noContent().build();
    }
}
