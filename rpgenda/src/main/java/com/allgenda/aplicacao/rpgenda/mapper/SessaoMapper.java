package com.allgenda.aplicacao.rpgenda.mapper;

import com.allgenda.aplicacao.rpgenda.dto.response.SessaoResponseDTO;
import com.allgenda.aplicacao.rpgenda.model.Sessao;
import com.allgenda.framework.model.Encontro;
import com.allgenda.framework.model.VisibilidadeAnotacao;
import org.hibernate.Hibernate;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class SessaoMapper {

    // o encontro pode chegar como proxy do Hibernate; unproxy devolve a Sessao de verdade (veja o CampanhaMapper)
    public SessaoResponseDTO toDto(Encontro encontro) {
        Encontro sessao = (Encontro) Hibernate.unproxy(encontro);
        return new SessaoResponseDTO(
            sessao.getId(),
            sessao.getData(),
            sessao.getHorario(),
            sessao instanceof Sessao s ? s.getTitulo() : null,
            sessao instanceof Sessao s ? s.getModalidade() : null,
            sessao instanceof Sessao s ? s.getArco() : null,
            sessao.resumo(),
            sessao.getGrupo().getId(),
            sessao.getGrupo().getNome(),
            sessao.isCancelada(),
            sessao.getAnotacoes().stream().filter(a -> a.getVisibilidade() == VisibilidadeAnotacao.GRUPO).count()
        );
    }

    public List<SessaoResponseDTO> toDtoList(List<Encontro> sessoes) {
        return sessoes.stream().map(this::toDto).toList();
    }
}
