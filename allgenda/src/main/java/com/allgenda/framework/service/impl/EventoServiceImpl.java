package com.allgenda.framework.service.impl;

import com.allgenda.framework.exception.GrupoNaoEncontradoException;
import com.allgenda.framework.exception.RequisicaoInvalidaException;
import com.allgenda.framework.acesso.AcessoAoGrupo;
import com.allgenda.framework.model.Evento;
import com.allgenda.framework.model.Grupo;
import com.allgenda.framework.repository.EventoRepository;
import com.allgenda.framework.repository.GrupoRepository;
import com.allgenda.framework.service.EventoService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class EventoServiceImpl implements EventoService {

    private static final String SEM_ACESSO = "Somente participantes do grupo acessam os eventos dele.";
    private static final int TAMANHO_MAXIMO_DESCRICAO = 500;

    private final EventoRepository eventos;
    private final GrupoRepository grupos;
    private final AcessoAoGrupo acesso;

    public EventoServiceImpl(EventoRepository eventos, GrupoRepository grupos, AcessoAoGrupo acesso) {
        this.eventos = eventos;
        this.grupos = grupos;
        this.acesso = acesso;
    }

    // Fluxo fixo: valida o que é comum, confere o grupo e a permissão e grava o evento que a aplicação montou.
    @Override
    @Transactional
    public Evento criar(Evento evento, UUID grupoId) {
        if (grupoId == null) {
            throw new RequisicaoInvalidaException("O id do grupo é obrigatório.");
        }
        if (evento.getDescricao() == null || evento.getDescricao().isBlank()
                || evento.getDescricao().trim().length() > TAMANHO_MAXIMO_DESCRICAO) {
            throw new RequisicaoInvalidaException("Informe uma descrição de até " + TAMANHO_MAXIMO_DESCRICAO + " caracteres.");
        }
        if (evento.getData() == null) {
            throw new RequisicaoInvalidaException("A data do evento é obrigatória.");
        }
        evento.validarAplicacao();                                        // 400, o que é só da subclasse

        Grupo grupo = grupos.findById(grupoId)
                .orElseThrow(() -> new GrupoNaoEncontradoException(grupoId));  // 404
        acesso.exigirDono(grupo.getId(), "Você não tem permissão para criar eventos neste grupo."); // 403

        evento.setGrupo(grupo);
        evento.setDescricao(evento.getDescricao().trim());
        return eventos.save(evento);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Evento> listarPorGrupo(UUID grupoId) {
        if (grupoId == null) {
            throw new RequisicaoInvalidaException("O id do grupo é obrigatório.");
        }
        // diferencia um grupo sem eventos de um grupo inexistente
        if (!grupos.existsById(grupoId)) {
            throw new GrupoNaoEncontradoException(grupoId);
        }
        acesso.exigirParticipanteAceito(grupoId, SEM_ACESSO);
        return eventos.findByGrupoIdOrderByDataAscIdAsc(grupoId);
    }
}
