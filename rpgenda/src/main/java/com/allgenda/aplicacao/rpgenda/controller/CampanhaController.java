package com.allgenda.aplicacao.rpgenda.controller;

import com.allgenda.aplicacao.rpgenda.dto.request.CampanhaRequestDTO;
import com.allgenda.aplicacao.rpgenda.dto.request.CampanhaUpdateDTO;
import com.allgenda.aplicacao.rpgenda.dto.response.CampanhaResponseDTO;
import com.allgenda.aplicacao.rpgenda.mapper.CampanhaMapper;
import com.allgenda.aplicacao.rpgenda.model.Campanha;
import com.allgenda.framework.exception.GrupoNaoEncontradoException;
import com.allgenda.framework.exception.RequisicaoInvalidaException;
import com.allgenda.framework.service.GrupoService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

// As rotas da campanha, simétricas às da disciplina no AllGenda: a aplicação monta o objeto concreto e o
// núcleo (GrupoService) faz o resto (acesso, validação comum, gravação).
@RestController
@RequestMapping("/api/campanhas")
public class CampanhaController {

    private final GrupoService service;
    private final CampanhaMapper mapper;

    public CampanhaController(GrupoService service, CampanhaMapper mapper) {
        this.service = service;
        this.mapper = mapper;
    }

    @PostMapping
    public ResponseEntity<CampanhaResponseDTO> cadastrar(@RequestBody CampanhaRequestDTO dto) {
        Campanha campanha = new Campanha();
        campanha.setNome(dto.nome());
        campanha.setDescricao(dto.descricao());
        campanha.setSistema(dto.sistema());
        campanha.setTema(dto.tema());
        CampanhaResponseDTO criada = mapper.toDto(service.criar(campanha));
        return ResponseEntity.status(HttpStatus.CREATED).body(criada);
    }

    @GetMapping
    public List<CampanhaResponseDTO> listarDoUsuario() {
        return mapper.toDtoList(service.listarDoUsuario());
    }

    @GetMapping("/{id}")
    public CampanhaResponseDTO buscarPorId(@PathVariable UUID id) {
        return mapper.toDto(service.buscarPorId(id));
    }

    @PatchMapping("/{id}")
    public CampanhaResponseDTO atualizar(@PathVariable UUID id, @RequestBody CampanhaUpdateDTO dto) {
        // núcleo: 404 e só o dono; um grupo que não é campanha não existe para esta rota
        if (!(service.buscarParaEdicao(id) instanceof Campanha campanha)) {
            throw new GrupoNaoEncontradoException(id);
        }
        if (dto == null) {
            throw new RequisicaoInvalidaException("Corpo da requisição é obrigatório.");
        }
        campanha.setDescricao(dto.descricao());                          // ausente ou em branco: sem descrição
        campanha.setSistema(dto.sistema());                              // os dois a seguir são obrigatórios:
        campanha.setTema(dto.tema());                                    // o núcleo chama validarAplicacao() e responde 400
        return mapper.toDto((Campanha) service.atualizar(campanha));     // núcleo: confere, valida e grava
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> excluir(@PathVariable UUID id) {
        service.excluir(id);
        return ResponseEntity.noContent().build();
    }
}
