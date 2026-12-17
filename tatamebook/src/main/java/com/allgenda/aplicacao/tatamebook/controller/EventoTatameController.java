package com.allgenda.aplicacao.tatamebook.controller;

import com.allgenda.aplicacao.tatamebook.dto.request.EventoTatameRequestDTO;
import com.allgenda.aplicacao.tatamebook.dto.response.EventoTatameResponseDTO;
import com.allgenda.aplicacao.tatamebook.mapper.EventoTatameMapper;
import com.allgenda.aplicacao.tatamebook.model.EventoTatame;
import com.allgenda.framework.service.EventoService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

// As rotas do evento da turma, simétricas às da avaliação no AllGenda e às da sessão especial no RPGenda
// (criar e listar).
@RestController
@RequestMapping("/api/eventos")
public class EventoTatameController {

    private final EventoService service;
    private final EventoTatameMapper mapper;

    public EventoTatameController(EventoService service, EventoTatameMapper mapper) {
        this.service = service;
        this.mapper = mapper;
    }

    @PostMapping
    public ResponseEntity<EventoTatameResponseDTO> cadastrar(@RequestBody EventoTatameRequestDTO dto) {
        EventoTatame evento = new EventoTatame();
        evento.setDescricao(dto.descricao());
        evento.setData(dto.data());
        evento.setTipo(dto.tipo());                                   // obrigatório: validarAplicacao() responde 400
        evento.setLocal(dto.local());
        return ResponseEntity.status(HttpStatus.CREATED).body(mapper.toDto(service.criar(evento, dto.turmaId())));
    }

    @GetMapping
    public List<EventoTatameResponseDTO> listarPorTurma(@RequestParam UUID turmaId) {
        return mapper.toDtoList(service.listarPorGrupo(turmaId));
    }
}
