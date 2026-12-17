package com.allgenda.aplicacao.tatamebook.controller;

import com.allgenda.aplicacao.tatamebook.dto.request.TreinoRequestDTO;
import com.allgenda.aplicacao.tatamebook.dto.request.TreinoUpdateDTO;
import com.allgenda.aplicacao.tatamebook.dto.response.TreinoResponseDTO;
import com.allgenda.aplicacao.tatamebook.mapper.TreinoMapper;
import com.allgenda.aplicacao.tatamebook.model.Treino;
import com.allgenda.framework.exception.EncontroNaoEncontradoException;
import com.allgenda.framework.exception.RequisicaoInvalidaException;
import com.allgenda.framework.service.EncontroService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

// As rotas do treino, simétricas às da aula no AllGenda e às da sessão no RPGenda.
@RestController
@RequestMapping("/api/treinos")
public class TreinoController {

    private final EncontroService service;
    private final TreinoMapper mapper;

    public TreinoController(EncontroService service, TreinoMapper mapper) {
        this.service = service;
        this.mapper = mapper;
    }

    @PostMapping
    public ResponseEntity<TreinoResponseDTO> cadastrar(@RequestBody TreinoRequestDTO dto) {
        Treino treino = new Treino();
        treino.setData(dto.data());
        treino.setHorario(dto.horario());
        treino.setTema(dto.tema());                                  // vazio: "Treino"
        treino.setTipo(dto.tipo());
        treino.setLocal(dto.local());
        TreinoResponseDTO criado = mapper.toDto(service.criar(treino, dto.turmaId()));
        return ResponseEntity.status(HttpStatus.CREATED).body(criado);
    }

    @GetMapping
    public List<TreinoResponseDTO> listarPorTurma(@RequestParam UUID turmaId) {
        return mapper.toDtoList(service.listarPorGrupo(turmaId));
    }

    @GetMapping("/{id}")
    public TreinoResponseDTO buscarPorId(@PathVariable UUID id) {
        return mapper.toDto(service.buscarPorId(id));
    }

    @PatchMapping("/{id}")
    public TreinoResponseDTO atualizar(@PathVariable UUID id, @RequestBody TreinoUpdateDTO dto) {
        // núcleo: 404 e só o dono; um encontro que não é treino não existe para esta rota
        if (!(service.buscarParaEdicao(id) instanceof Treino treino)) {
            throw new EncontroNaoEncontradoException(id);
        }
        if (dto == null) {
            throw new RequisicaoInvalidaException("Corpo da requisição é obrigatório.");
        }
        // o que veio nulo continua como estava
        if (dto.data() != null) treino.setData(dto.data());
        if (dto.horario() != null) treino.setHorario(dto.horario());
        if (dto.tema() != null) treino.setTema(dto.tema());          // em branco: volta a "Treino"
        if (dto.tipo() != null) treino.setTipo(dto.tipo());
        if (dto.local() != null) treino.setLocal(dto.local());       // em branco: sem local
        if (dto.cancelada() != null) treino.setCancelada(dto.cancelada());
        return mapper.toDto((Treino) service.atualizar(treino));     // núcleo: confere, valida e grava
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> excluir(@PathVariable UUID id) {
        service.excluir(id);
        return ResponseEntity.noContent().build();
    }
}
