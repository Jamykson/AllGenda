package com.allgenda.framework.recomendacao;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import com.allgenda.framework.model.Encontro;
import com.allgenda.framework.model.Evento;
import com.allgenda.framework.model.Grupo;
import com.allgenda.framework.model.Recorrencia;

// Tudo o que o gancho gerar() pode consultar para escolher as recomendações; o núcleo já conferiu o acesso.
// encontroEmDestaque é o encontro da página em que a pessoa está (nulo na página do grupo); recorrencia é
// nula quando o grupo não tem horário fixo; encontros vêm em ordem de data e horário, e eventos em ordem de data.
// usuarioId é a pessoa que pediu as recomendações; encontrosAnotadosPeloUsuario guarda os ids dos encontros em que
// ela já escreveu alguma anotação (do grupo ou privada), para as regras que dependem de quem pergunta.
public record ContextoDeRecomendacao(Grupo grupo,
                                     Encontro encontroEmDestaque,
                                     List<Encontro> encontros,
                                     List<Evento> eventos,
                                     LocalDate hoje,
                                     boolean usuarioEhDono,
                                     Recorrencia recorrencia,
                                     UUID usuarioId,
                                     Set<UUID> encontrosAnotadosPeloUsuario) {

    // a pessoa que pediu as recomendações já escreveu alguma anotação neste encontro?
    public boolean usuarioJaAnotou(Encontro encontro) {
        return encontrosAnotadosPeloUsuario.contains(encontro.getId());
    }
}
