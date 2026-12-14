package com.allgenda.aplicacao.rpgenda.mapper;

import com.allgenda.aplicacao.rpgenda.dto.response.SessaoEspecialResponseDTO;
import com.allgenda.aplicacao.rpgenda.model.SessaoEspecial;
import com.allgenda.framework.model.Evento;
import org.hibernate.Hibernate;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class SessaoEspecialMapper {

    // no RPGenda todo evento é uma SessaoEspecial (o único tipo de evento registrado)
    public SessaoEspecialResponseDTO toDto(Evento evento) {
        SessaoEspecial sessao = (SessaoEspecial) Hibernate.unproxy(evento); // pode ser proxy do Hibernate
        return new SessaoEspecialResponseDTO(
            sessao.getId(),
            sessao.getDescricao(),
            sessao.getData(),
            sessao.getTipo(),
            sessao.getGrupo().getId(),
            sessao.getGrupo().getNome(),
            sessao.getDuracaoEstimadaHoras()
        );
    }

    public List<SessaoEspecialResponseDTO> toDtoList(List<Evento> sessoes) {
        return sessoes.stream().map(this::toDto).toList();
    }
}
