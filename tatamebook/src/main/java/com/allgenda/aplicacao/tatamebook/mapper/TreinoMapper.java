package com.allgenda.aplicacao.tatamebook.mapper;

import com.allgenda.aplicacao.tatamebook.dto.response.TreinoResponseDTO;
import com.allgenda.aplicacao.tatamebook.model.Treino;
import com.allgenda.framework.model.Encontro;
import com.allgenda.framework.model.VisibilidadeAnotacao;
import org.hibernate.Hibernate;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class TreinoMapper {

    // o encontro pode chegar como proxy do Hibernate; unproxy devolve o Treino de verdade (veja o TurmaMapper)
    public TreinoResponseDTO toDto(Encontro encontro) {
        Encontro treino = (Encontro) Hibernate.unproxy(encontro);
        return new TreinoResponseDTO(
            treino.getId(),
            treino.getData(),
            treino.getHorario(),
            treino instanceof Treino t ? t.getTema() : null,
            treino instanceof Treino t ? t.getTipo() : null,
            treino instanceof Treino t ? t.getLocal() : null,
            treino.resumo(),
            treino.getGrupo().getId(),
            treino.getGrupo().getNome(),
            treino.isCancelada(),
            treino.getAnotacoes().stream().filter(a -> a.getVisibilidade() == VisibilidadeAnotacao.GRUPO).count()
        );
    }

    public List<TreinoResponseDTO> toDtoList(List<Encontro> treinos) {
        return treinos.stream().map(this::toDto).toList();
    }
}
