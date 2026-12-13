package com.allgenda.framework.controller;

import com.allgenda.framework.dto.response.AnotacaoResponseDTO;
import com.allgenda.framework.mapper.AnotacaoMapper;
import com.allgenda.framework.service.AnotacaoService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/grupos/{grupoId}/anotacoes")
public class AnotacaoColegaController {

    private final AnotacaoService service;
    private final AnotacaoMapper mapper;

    public AnotacaoColegaController(AnotacaoService service, AnotacaoMapper mapper) {
        this.service = service;
        this.mapper = mapper;
    }

    @GetMapping("/colegas")
    public List<AnotacaoResponseDTO> listar(@PathVariable UUID grupoId) {
        return mapper.toDtoList(service.listarDosColegas(grupoId));
    }
}