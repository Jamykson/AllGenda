package com.allgenda.aplicacao.tatamebook.mapper;

import com.allgenda.aplicacao.tatamebook.dto.response.EventoTatameResponseDTO;
import com.allgenda.aplicacao.tatamebook.model.EventoTatame;
import com.allgenda.framework.model.Evento;
import org.hibernate.Hibernate;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class EventoTatameMapper {

    // no TatameBook todo evento é um EventoTatame (o único tipo de evento da aplicação)
    public EventoTatameResponseDTO toDto(Evento evento) {
        EventoTatame eventoTatame = (EventoTatame) Hibernate.unproxy(evento); // pode ser proxy do Hibernate
        return new EventoTatameResponseDTO(
            eventoTatame.getId(),
            eventoTatame.getDescricao(),
            eventoTatame.getData(),
            eventoTatame.getTipo(),
            eventoTatame.getGrupo().getId(),
            eventoTatame.getGrupo().getNome(),
            eventoTatame.getLocal()
        );
    }

    public List<EventoTatameResponseDTO> toDtoList(List<Evento> eventos) {
        return eventos.stream().map(this::toDto).toList();
    }
}
