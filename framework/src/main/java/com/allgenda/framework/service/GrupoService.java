package com.allgenda.framework.service;

import com.allgenda.framework.model.Grupo;

import java.util.List;
import java.util.UUID;

public interface GrupoService {
    // grava o grupo que a aplicação montou (ex.: uma Disciplina); quem cria vira o dono, com a participação já aceita
    Grupo criar(Grupo grupo);
    // os grupos em que a pessoa logada tem participação ACEITO
    List<Grupo> listarDoUsuario();
    Grupo buscarPorId(UUID id);
    // Edição em dois passos. 1) a aplicação pede o grupo para editar: 404 se não existe e 403 se quem pede não
    // é o dono, antes de qualquer alteração. 2) altera os campos (os comuns e os da subclasse) e o devolve aqui.
    Grupo buscarParaEdicao(UUID id);

    // confere o dono de novo, valida (o que é comum e validarAplicacao()), normaliza a descrição e grava
    Grupo atualizar(Grupo grupo);
    // apaga o grupo e tudo o que é dele, inclusive participações, recorrência e arquivos das imagens
    void excluir(UUID id);
}
