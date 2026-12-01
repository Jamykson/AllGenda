package com.allgenda.framework.controller;

import java.util.List;
import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.allgenda.framework.dto.request.RecorrenciaRequestDTO;
import com.allgenda.framework.dto.response.RecorrenciaResponseDTO;
import com.allgenda.framework.mapper.RecorrenciaMapper;
import com.allgenda.framework.service.DadosDaRecorrencia;
import com.allgenda.framework.service.RecorrenciaService;

@RestController
@RequestMapping("/api")
public class RecorrenciaController {

    private final RecorrenciaService service;
    private final RecorrenciaMapper mapper;

    public RecorrenciaController(RecorrenciaService service, RecorrenciaMapper mapper) {
        this.service = service;
        this.mapper = mapper;
    }

    // as recorrências de todos os grupos da pessoa, para a agenda e a pesquisa
    @GetMapping("/recorrencias")
    public List<RecorrenciaResponseDTO> listar() {
        return mapper.toDtoList(service.listarDoUsuario());
    }

    @GetMapping("/grupos/{grupoId}/recorrencia")
    public RecorrenciaResponseDTO buscar(@PathVariable UUID grupoId) {
        return mapper.toDto(service.buscar(grupoId));
    }

    @PutMapping("/grupos/{grupoId}/recorrencia")
    public RecorrenciaResponseDTO salvar(@PathVariable UUID grupoId, @RequestBody RecorrenciaRequestDTO dto) {
        DadosDaRecorrencia dados = dto == null ? null : new DadosDaRecorrencia(dto.diasSemana(), dto.horaInicio(),
                dto.horaFim(), dto.dataInicio(), dto.dataFim(), dto.frequencia());
        return mapper.toDto(service.salvar(grupoId, dados));
    }

    @DeleteMapping("/grupos/{grupoId}/recorrencia")
    public ResponseEntity<Void> remover(@PathVariable UUID grupoId) {
        service.remover(grupoId);
        return ResponseEntity.noContent().build();
    }
}
