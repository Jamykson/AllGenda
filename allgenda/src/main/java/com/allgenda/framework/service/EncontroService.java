package com.allgenda.framework.service;

import com.allgenda.framework.model.Encontro;

import java.util.List;
import java.util.UUID;

public interface EncontroService {
    // grava o encontro que a aplicação montou (ex.: uma Aula) no grupo indicado; só o dono
    Encontro criar(Encontro encontro, UUID grupoId);
    List<Encontro> listarPorGrupo(UUID grupoId);
    Encontro buscarPorId(UUID id);
    // edita data, horário e tópico e marca ou desmarca o cancelamento (o que vier nulo não muda)
    Encontro atualizar(UUID id, AtualizacaoDeEncontro atualizacao);
    // apaga também as anotações (inclusive privadas) e as imagens, com os arquivos
    void excluir(UUID id);
}
