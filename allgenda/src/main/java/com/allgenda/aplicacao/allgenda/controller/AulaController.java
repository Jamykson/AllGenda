package com.allgenda.aplicacao.allgenda.controller;

import com.allgenda.aplicacao.allgenda.dto.request.AulaRequestDTO;
import com.allgenda.aplicacao.allgenda.dto.request.AulaUpdateDTO;
import com.allgenda.aplicacao.allgenda.dto.response.AulaResponseDTO;
import com.allgenda.aplicacao.allgenda.mapper.AulaMapper;
import com.allgenda.aplicacao.allgenda.model.Aula;
import com.allgenda.framework.exception.EncontroNaoEncontradoException;
import com.allgenda.framework.exception.RequisicaoInvalidaException;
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
        aula.setLocal(dto.local());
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
        // núcleo: 404 e só o dono; um encontro que não é aula não existe para esta rota
        if (!(service.buscarParaEdicao(id) instanceof Aula aula)) {
            throw new EncontroNaoEncontradoException(id);
        }
        if (dto == null) {
            throw new RequisicaoInvalidaException("Corpo da requisição é obrigatório.");
        }
        // o que veio nulo continua como estava
        if (dto.data() != null) aula.setData(dto.data());
        if (dto.horario() != null) aula.setHorario(dto.horario());
        if (dto.topico() != null) aula.setTopico(dto.topico());   // texto em branco limpa o tópico
        if (dto.local() != null) aula.setLocal(dto.local());      // texto em branco limpa o local
        if (dto.cancelada() != null) aula.setCancelada(dto.cancelada());
        return mapper.toDto((Aula) service.atualizar(aula));          // núcleo: confere, valida e grava
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> excluir(@PathVariable UUID id) {
        service.excluir(id);
        return ResponseEntity.noContent().build();
    }
}
