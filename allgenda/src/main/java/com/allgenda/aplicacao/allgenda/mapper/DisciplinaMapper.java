package com.allgenda.aplicacao.allgenda.mapper;

import com.allgenda.aplicacao.allgenda.dto.response.DisciplinaResponseDTO;
import com.allgenda.aplicacao.allgenda.model.Disciplina;
import com.allgenda.framework.model.Grupo;
import org.hibernate.Hibernate;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class DisciplinaMapper {

    // O grupo pode chegar como proxy do Hibernate (a participação o carrega de forma preguiçosa): o proxy é uma
    // subclasse de Grupo, nunca de Disciplina, então o instanceof falharia e os atributos sumiriam. Hibernate.unproxy
    // devolve o objeto de verdade, que é a Disciplina.
    public DisciplinaResponseDTO toDto(Grupo grupo){
        Grupo disciplina = (Grupo) Hibernate.unproxy(grupo);
        return new DisciplinaResponseDTO(
            disciplina.getId(),
            disciplina.getNome(),
            disciplina.getDescricao(),
            disciplina instanceof Disciplina d ? d.getCodigo() : null,
            disciplina instanceof Disciplina d ? d.getProfessor() : null,
            disciplina instanceof Disciplina d ? d.getSemestre() : null,
            disciplina.rotulo()
        );
    }

    public List<DisciplinaResponseDTO> toDtoList(List<Grupo> disciplinas) {
        return disciplinas.stream().map(this::toDto).toList();
    }
}