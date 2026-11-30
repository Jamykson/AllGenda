package com.allgenda.aplicacao.allgenda.controller;

import com.allgenda.aplicacao.allgenda.dto.request.AvaliacaoRequestDTO;
import com.allgenda.aplicacao.allgenda.dto.response.AvaliacaoResponseDTO;
import com.allgenda.aplicacao.allgenda.mapper.AvaliacaoMapper;
import com.allgenda.aplicacao.allgenda.model.Avaliacao;
import com.allgenda.framework.exception.RequisicaoInvalidaException;
import com.allgenda.framework.service.EventoService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/avaliacoes")
public class AvaliacaoController {

    private final EventoService service;
    private final AvaliacaoMapper mapper;

    public AvaliacaoController(EventoService service, AvaliacaoMapper mapper) {
        this.service = service;
        this.mapper = mapper;
    }

    @PostMapping
    public ResponseEntity<AvaliacaoResponseDTO> cadastrar(@RequestBody AvaliacaoRequestDTO dto) {
        if (dto.tipo() == null) {
            throw new RequisicaoInvalidaException("O tipo da avaliação é obrigatório: PROVA ou ENTREGA.");
        }
        Avaliacao avaliacao = new Avaliacao();
        avaliacao.setDescricao(dto.descricao());
        avaliacao.setData(dto.data());
        avaliacao.setTipo(dto.tipo());
        avaliacao.setPeso(dto.peso());
        return ResponseEntity.status(HttpStatus.CREATED).body(mapper.toDto(service.criar(avaliacao, dto.disciplinaId())));
    }

    @GetMapping
    public List<AvaliacaoResponseDTO> listarPorDisciplina(@RequestParam UUID disciplinaId) {
        return mapper.toDtoList(service.listarPorGrupo(disciplinaId));
    }
}
