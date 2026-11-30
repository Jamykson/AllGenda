package com.allgenda.aplicacao.allgenda.mapper;

import com.allgenda.aplicacao.allgenda.dto.response.DisciplinaResponseDTO;
import com.allgenda.aplicacao.allgenda.model.Disciplina;
import com.allgenda.framework.model.Grupo;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class DisciplinaMapper {

    public DisciplinaResponseDTO toDto(Grupo disciplina){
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