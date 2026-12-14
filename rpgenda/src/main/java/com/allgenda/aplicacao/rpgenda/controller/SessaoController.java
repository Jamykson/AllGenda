package com.allgenda.aplicacao.rpgenda.controller;

import com.allgenda.aplicacao.rpgenda.dto.request.SessaoRequestDTO;
import com.allgenda.aplicacao.rpgenda.dto.request.SessaoUpdateDTO;
import com.allgenda.aplicacao.rpgenda.dto.response.SessaoResponseDTO;
import com.allgenda.aplicacao.rpgenda.mapper.SessaoMapper;
import com.allgenda.aplicacao.rpgenda.model.Sessao;
import com.allgenda.framework.exception.EncontroNaoEncontradoException;
import com.allgenda.framework.exception.RequisicaoInvalidaException;
import com.allgenda.framework.service.EncontroService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

// As rotas da sessão, simétricas às da aula no AllGenda.
@RestController
@RequestMapping("/api/sessoes")
public class SessaoController {

    private final EncontroService service;
    private final SessaoMapper mapper;

    public SessaoController(EncontroService service, SessaoMapper mapper) {
        this.service = service;
        this.mapper = mapper;
    }

    @PostMapping
    public ResponseEntity<SessaoResponseDTO> cadastrar(@RequestBody SessaoRequestDTO dto) {
        Sessao sessao = new Sessao();
        sessao.setData(dto.data());
        sessao.setHorario(dto.horario());
        sessao.setTitulo(dto.titulo());
        sessao.setModalidade(dto.modalidade());
        sessao.setArco(dto.arco());
        SessaoResponseDTO criada = mapper.toDto(service.criar(sessao, dto.campanhaId()));
        return ResponseEntity.status(HttpStatus.CREATED).body(criada);
    }

    @GetMapping
    public List<SessaoResponseDTO> listarPorCampanha(@RequestParam UUID campanhaId) {
        return mapper.toDtoList(service.listarPorGrupo(campanhaId));
    }

    @GetMapping("/{id}")
    public SessaoResponseDTO buscarPorId(@PathVariable UUID id) {
        return mapper.toDto(service.buscarPorId(id));
    }

    @PatchMapping("/{id}")
    public SessaoResponseDTO atualizar(@PathVariable UUID id, @RequestBody SessaoUpdateDTO dto) {
        // núcleo: 404 e só o dono; um encontro que não é sessão não existe para esta rota
        if (!(service.buscarParaEdicao(id) instanceof Sessao sessao)) {
            throw new EncontroNaoEncontradoException(id);
        }
        if (dto == null) {
            throw new RequisicaoInvalidaException("Corpo da requisição é obrigatório.");
        }
        // o que veio nulo continua como estava
        if (dto.data() != null) sessao.setData(dto.data());
        if (dto.horario() != null) sessao.setHorario(dto.horario());
        if (dto.titulo() != null) sessao.setTitulo(dto.titulo());          // em branco: 400 (obrigatório)
        if (dto.modalidade() != null) sessao.setModalidade(dto.modalidade());
        if (dto.arco() != null) sessao.setArco(dto.arco());                // em branco: 400 (obrigatório)
        if (dto.cancelada() != null) sessao.setCancelada(dto.cancelada());
        return mapper.toDto((Sessao) service.atualizar(sessao));            // núcleo: confere, valida e grava
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> excluir(@PathVariable UUID id) {
        service.excluir(id);
        return ResponseEntity.noContent().build();
    }
}
