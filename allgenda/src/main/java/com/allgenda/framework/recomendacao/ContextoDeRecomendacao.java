package com.allgenda.framework.recomendacao;

import java.time.LocalDate;
import java.util.List;

import com.allgenda.framework.model.Encontro;
import com.allgenda.framework.model.Evento;
import com.allgenda.framework.model.Grupo;
import com.allgenda.framework.model.Recorrencia;

// Tudo o que o gancho gerar() pode consultar para escolher as recomendações; o núcleo já conferiu o acesso.
// encontroEmDestaque é o encontro da página em que a pessoa está (nulo na página do grupo); recorrencia é
// nula quando o grupo não tem horário fixo; encontros vêm em ordem de data e horário, e eventos em ordem de data.
public record ContextoDeRecomendacao(Grupo grupo,
                                     Encontro encontroEmDestaque,
                                     List<Encontro> encontros,
                                     List<Evento> eventos,
                                     LocalDate hoje,
                                     boolean usuarioEhDono,
                                     Recorrencia recorrencia) {
}
