package com.allgenda.aplicacao.allgenda.mapper;

import com.allgenda.aplicacao.allgenda.dto.response.AulaResponseDTO;
import com.allgenda.aplicacao.allgenda.model.Aula;
import com.allgenda.framework.model.Encontro;
import org.hibernate.Hibernate;
import com.allgenda.framework.model.VisibilidadeAnotacao;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class AulaMapper {

    // o encontro pode chegar como proxy do Hibernate; unproxy devolve a Aula de verdade (veja o DisciplinaMapper)
    public AulaResponseDTO toDto(Encontro encontro){
        Encontro aula = (Encontro) Hibernate.unproxy(encontro);
        return new AulaResponseDTO(
            aula.getId(),
            aula.getData(),
            aula.getHorario(),
            aula instanceof Aula a ? a.getTopico() : null,
            aula instanceof Aula a ? a.getLocal() : null,
            aula.resumo(),
            aula.getGrupo().getId(),
            aula.getGrupo().getNome(),
            aula.isCancelada(),
            aula.getAnotacoes().stream().filter(a -> a.getVisibilidade() == VisibilidadeAnotacao.GRUPO).count()
        );
    }

    public List<AulaResponseDTO> toDtoList(List<Encontro> aulas) {
        return aulas.stream().map(this::toDto).toList();
    }
}