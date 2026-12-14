package com.allgenda.aplicacao.rpgenda.controller;

import com.allgenda.aplicacao.rpgenda.dto.request.SessaoEspecialRequestDTO;
import com.allgenda.aplicacao.rpgenda.dto.response.SessaoEspecialResponseDTO;
import com.allgenda.aplicacao.rpgenda.mapper.SessaoEspecialMapper;
import com.allgenda.aplicacao.rpgenda.model.SessaoEspecial;
import com.allgenda.framework.service.EventoService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

// As rotas da sessão especial, simétricas às da avaliação no AllGenda (criar e listar).
@RestController
@RequestMapping("/api/sessoes-especiais")
public class SessaoEspecialController {

    private final EventoService service;
    private final SessaoEspecialMapper mapper;

    public SessaoEspecialController(EventoService service, SessaoEspecialMapper mapper) {
        this.service = service;
        this.mapper = mapper;
    }

    @PostMapping
    public ResponseEntity<SessaoEspecialResponseDTO> cadastrar(@RequestBody SessaoEspecialRequestDTO dto) {
        SessaoEspecial sessao = new SessaoEspecial();
        sessao.setDescricao(dto.descricao());
        sessao.setData(dto.data());
        sessao.setTipo(dto.tipo());                                   // obrigatório: validarAplicacao() responde 400
        sessao.setDuracaoEstimadaHoras(dto.duracaoEstimadaHoras());
        return ResponseEntity.status(HttpStatus.CREATED).body(mapper.toDto(service.criar(sessao, dto.campanhaId())));
    }

    @GetMapping
    public List<SessaoEspecialResponseDTO> listarPorCampanha(@RequestParam UUID campanhaId) {
        return mapper.toDtoList(service.listarPorGrupo(campanhaId));
    }
}
