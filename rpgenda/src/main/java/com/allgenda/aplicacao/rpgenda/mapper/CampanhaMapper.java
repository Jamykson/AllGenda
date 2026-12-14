package com.allgenda.aplicacao.rpgenda.mapper;

import com.allgenda.aplicacao.rpgenda.dto.response.CampanhaResponseDTO;
import com.allgenda.aplicacao.rpgenda.model.Campanha;
import com.allgenda.framework.model.Grupo;
import org.hibernate.Hibernate;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class CampanhaMapper {

    // O grupo pode chegar como proxy do Hibernate (a participação o carrega de forma preguiçosa): o proxy é uma
    // subclasse de Grupo, nunca de Campanha, então o instanceof falharia e os atributos sumiriam. Hibernate.unproxy
    // devolve o objeto de verdade, que é a Campanha.
    public CampanhaResponseDTO toDto(Grupo grupo) {
        Grupo campanha = (Grupo) Hibernate.unproxy(grupo);
        return new CampanhaResponseDTO(
            campanha.getId(),
            campanha.getNome(),
            campanha.getDescricao(),
            campanha instanceof Campanha c ? c.getSistema() : null,
            campanha instanceof Campanha c ? c.getTema() : null,
            campanha.rotulo()
        );
    }

    public List<CampanhaResponseDTO> toDtoList(List<Grupo> campanhas) {
        return campanhas.stream().map(this::toDto).toList();
    }
}
