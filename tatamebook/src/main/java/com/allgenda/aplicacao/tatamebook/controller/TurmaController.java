package com.allgenda.aplicacao.tatamebook.controller;

import com.allgenda.aplicacao.tatamebook.dto.request.TurmaRequestDTO;
import com.allgenda.aplicacao.tatamebook.dto.request.TurmaUpdateDTO;
import com.allgenda.aplicacao.tatamebook.dto.response.TurmaResponseDTO;
import com.allgenda.aplicacao.tatamebook.mapper.TurmaMapper;
import com.allgenda.aplicacao.tatamebook.model.Turma;
import com.allgenda.framework.exception.GrupoNaoEncontradoException;
import com.allgenda.framework.exception.RequisicaoInvalidaException;
import com.allgenda.framework.service.GrupoService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

// As rotas da turma, simétricas às da disciplina no AllGenda e às da campanha no RPGenda: a aplicação monta o
// objeto concreto e o núcleo (GrupoService) faz o resto (acesso, validação comum, gravação).
@RestController
@RequestMapping("/api/turmas")
public class TurmaController {

    private final GrupoService service;
    private final TurmaMapper mapper;

    public TurmaController(GrupoService service, TurmaMapper mapper) {
        this.service = service;
        this.mapper = mapper;
    }

    @PostMapping
    public ResponseEntity<TurmaResponseDTO> cadastrar(@RequestBody TurmaRequestDTO dto) {
        Turma turma = new Turma();
        turma.setNome(dto.nome());
        turma.setDescricao(dto.descricao());
        turma.setModalidade(dto.modalidade());                      // obrigatória: validarAplicacao() responde 400
        turma.setNivel(dto.nivel());
        turma.setSemanasPadraoDoAssistente(dto.semanasPadraoDoAssistente());
        TurmaResponseDTO criada = mapper.toDto(service.criar(turma));
        return ResponseEntity.status(HttpStatus.CREATED).body(criada);
    }

    @GetMapping
    public List<TurmaResponseDTO> listarDoUsuario() {
        return mapper.toDtoList(service.listarDoUsuario());
    }

    @GetMapping("/{id}")
    public TurmaResponseDTO buscarPorId(@PathVariable UUID id) {
        return mapper.toDto(service.buscarPorId(id));
    }

    @PatchMapping("/{id}")
    public TurmaResponseDTO atualizar(@PathVariable UUID id, @RequestBody TurmaUpdateDTO dto) {
        // núcleo: 404 e só o dono; um grupo que não é turma não existe para esta rota
        if (!(service.buscarParaEdicao(id) instanceof Turma turma)) {
            throw new GrupoNaoEncontradoException(id);
        }
        if (dto == null) {
            throw new RequisicaoInvalidaException("Corpo da requisição é obrigatório.");
        }
        turma.setDescricao(dto.descricao());                        // ausente ou em branco: sem descrição
        turma.setModalidade(dto.modalidade());                      // obrigatória: o núcleo chama validarAplicacao()
        turma.setNivel(dto.nivel());                                // ausente: sem nível
        turma.setSemanasPadraoDoAssistente(dto.semanasPadraoDoAssistente());    // ausente: o assistente usa todo o material
        return mapper.toDto((Turma) service.atualizar(turma));      // núcleo: confere, valida e grava
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> excluir(@PathVariable UUID id) {
        service.excluir(id);
        return ResponseEntity.noContent().build();
    }
}
