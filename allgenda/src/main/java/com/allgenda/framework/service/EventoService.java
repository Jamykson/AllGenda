package com.allgenda.framework.service;

import com.allgenda.framework.model.Evento;

import java.util.List;
import java.util.UUID;

public interface EventoService {
    // grava o evento que a aplicação montou (ex.: uma Avaliacao) no grupo indicado; só o dono
    Evento criar(Evento evento, UUID grupoId);
    // em ordem de data
    List<Evento> listarPorGrupo(UUID grupoId);
}
