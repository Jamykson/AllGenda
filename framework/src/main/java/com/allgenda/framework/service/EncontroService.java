package com.allgenda.framework.service;

import com.allgenda.framework.model.Encontro;

import java.util.List;
import java.util.UUID;

public interface EncontroService {
    // grava o encontro que a aplicação montou (ex.: uma Aula) no grupo indicado; só o dono
    Encontro criar(Encontro encontro, UUID grupoId);
    List<Encontro> listarPorGrupo(UUID grupoId);
    Encontro buscarPorId(UUID id);
    // Edição em dois passos. 1) a aplicação pede o encontro para editar: 404 se não existe e 403 se quem pede
    // não é o dono, antes de qualquer alteração. 2) altera os campos (data, horário, cancelada e os da
    // subclasse) e o devolve aqui.
    Encontro buscarParaEdicao(UUID id);

    // confere o dono de novo, valida (o que é comum e validarAplicacao()) e grava
    Encontro atualizar(Encontro encontro);
    // apaga também as anotações (inclusive privadas) e as imagens, com os arquivos
    void excluir(UUID id);
}
