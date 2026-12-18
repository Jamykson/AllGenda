package com.allgenda.aplicacao.tatamebook.mapper;

import com.allgenda.aplicacao.tatamebook.dto.response.TurmaResponseDTO;
import com.allgenda.aplicacao.tatamebook.model.Turma;
import com.allgenda.framework.model.Grupo;
import org.hibernate.Hibernate;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class TurmaMapper {

    // O grupo pode chegar como proxy do Hibernate (a participação o carrega de forma preguiçosa): o proxy é uma
    // subclasse de Grupo, nunca de Turma, então o instanceof falharia e os atributos sumiriam. Hibernate.unproxy
    // devolve o objeto de verdade, que é a Turma.
    public TurmaResponseDTO toDto(Grupo grupo) {
        Grupo turma = (Grupo) Hibernate.unproxy(grupo);
        return new TurmaResponseDTO(
            turma.getId(),
            turma.getNome(),
            turma.getDescricao(),
            turma instanceof Turma t ? t.getModalidade() : null,
            turma instanceof Turma t ? t.getNivel() : null,
            turma instanceof Turma t ? t.getSemanasPadraoDoAssistente() : null,
            turma.rotulo()
        );
    }

    public List<TurmaResponseDTO> toDtoList(List<Grupo> turmas) {
        return turmas.stream().map(this::toDto).toList();
    }
}
