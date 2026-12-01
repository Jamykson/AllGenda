package com.allgenda.aplicacao.allgenda.controller;

import com.allgenda.aplicacao.allgenda.dto.request.DisciplinaRequestDTO;
import com.allgenda.aplicacao.allgenda.dto.request.DisciplinaUpdateDTO;
import com.allgenda.aplicacao.allgenda.dto.response.DisciplinaResponseDTO;
import com.allgenda.aplicacao.allgenda.mapper.DisciplinaMapper;
import com.allgenda.aplicacao.allgenda.model.Disciplina;
import com.allgenda.framework.exception.GrupoNaoEncontradoException;
import com.allgenda.framework.exception.RequisicaoInvalidaException;
import com.allgenda.framework.service.GrupoService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/disciplinas") // prefixo em comum de todos os endpoints da classe
public class DisciplinaController {

    private final GrupoService service;
    private final DisciplinaMapper mapper;

    public DisciplinaController(GrupoService service, DisciplinaMapper mapper) {
        this.service = service;
        this.mapper = mapper;
    }

    @PostMapping // responde a requisições POST (criar algo novo no servidor)
    public ResponseEntity<DisciplinaResponseDTO> cadastrar (@RequestBody DisciplinaRequestDTO dto) { // @RequestBody diz ao Spring "pegue o JSON do corpo da requisição e converta automaticamente pro tipo especificado" (usando os nomes dos campos do record pra casar com as chaves do JSON).
        Disciplina disciplina = new Disciplina();
        disciplina.setNome(dto.nome());
        disciplina.setDescricao(dto.descricao());
        disciplina.setCodigo(dto.codigo());
        disciplina.setProfessor(dto.professor());
        disciplina.setSemestre(dto.semestre());
        DisciplinaResponseDTO criada = mapper.toDto(service.criar(disciplina));
        return ResponseEntity.status(HttpStatus.CREATED).body(criada); // Para um POST que cria algo, a convenção REST correta é devolver 201 Created, por isso definir o status manualmente.
    }

    @GetMapping // responde a requisições GET (buscar dado, sem alterar nada no servidor)
    public List<DisciplinaResponseDTO> listarDoUsuario() {
        return mapper.toDtoList(service.listarDoUsuario());
    }

    @GetMapping("/{id}") // sufixo específico desse endpoint
    public DisciplinaResponseDTO buscarPorId(@PathVariable UUID id) { // @PathVariable extrai o id da URL e já converte pro tipo UUID.
        return mapper.toDto(service.buscarPorId(id)); // busca por ID assume que o cliente já obteve o id de algum jeito antes.
    }

    @PatchMapping("/{id}")
    public DisciplinaResponseDTO atualizar(@PathVariable UUID id, @RequestBody DisciplinaUpdateDTO dto) {
        // núcleo: 404 e só o dono; um grupo que não é disciplina não existe para esta rota
        if (!(service.buscarParaEdicao(id) instanceof Disciplina disciplina)) {
            throw new GrupoNaoEncontradoException(id);
        }
        if (dto == null) {
            throw new RequisicaoInvalidaException("Corpo da requisição é obrigatório.");
        }
        disciplina.setDescricao(dto.descricao());                           // ausente ou em branco: sem descrição
        disciplina.setCodigo(dto.codigo());                                 // os três a seguir são obrigatórios:
        disciplina.setProfessor(dto.professor());                           // o núcleo chama validarAplicacao()
        disciplina.setSemestre(dto.semestre());                             // e responde 400 se faltar algum
        return mapper.toDto((Disciplina) service.atualizar(disciplina));    // núcleo: confere, valida e grava
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> excluir(@PathVariable UUID id) {
        service.excluir(id);
        return ResponseEntity.noContent().build();
    }
}