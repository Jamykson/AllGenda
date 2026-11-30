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
    // por ora só a descrição muda (ausente ou em branco: sem descrição)
    Grupo atualizarDescricao(UUID id, String descricao);
    // apaga o grupo e tudo o que é dele, inclusive participações, recorrência e arquivos das imagens
    void excluir(UUID id);
}
