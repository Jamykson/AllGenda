package com.allgenda.framework.recomendacao;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.transaction.annotation.Transactional;

import com.allgenda.framework.acesso.AcessoAoGrupo;
import com.allgenda.framework.exception.EncontroNaoEncontradoException;
import com.allgenda.framework.exception.GrupoNaoEncontradoException;
import com.allgenda.framework.model.Encontro;
import com.allgenda.framework.model.Evento;
import com.allgenda.framework.model.Grupo;
import com.allgenda.framework.repository.EncontroRepository;
import com.allgenda.framework.repository.EventoRepository;
import com.allgenda.framework.repository.GrupoRepository;
import com.allgenda.framework.repository.RecorrenciaRepository;

// Ponto variável 2: as recomendações. O fluxo é fixo (Template Method): conferir o acesso, reunir os dados do
// grupo, chamar gerar() e limpar o resultado (sem nulos, no máximo MAXIMO_RECOMENDACOES). A aplicação cria uma
// subclasse e sobrescreve só gerar(), que decide o que recomendar.
public abstract class Recomendador {

    public static final int MAXIMO_RECOMENDACOES = 4;

    private final GrupoRepository grupoRepository;
    private final EncontroRepository encontroRepository;
    private final EventoRepository eventoRepository;
    private final RecorrenciaRepository recorrenciaRepository;
    private final AcessoAoGrupo acesso;
    private final Clock relogio;

    protected Recomendador(GrupoRepository grupoRepository, EncontroRepository encontroRepository,
                           EventoRepository eventoRepository, RecorrenciaRepository recorrenciaRepository,
                           AcessoAoGrupo acesso, Clock relogio) {
        this.grupoRepository = grupoRepository;
        this.encontroRepository = encontroRepository;
        this.eventoRepository = eventoRepository;
        this.recorrenciaRepository = recorrenciaRepository;
        this.acesso = acesso;
        this.relogio = relogio;
    }

    // Recomendações para a pessoa logada. encontroId é o encontro da página em que ela está (opcional).
    // Erros: 404 se o grupo ou o encontro não existir (ou o encontro for de outro grupo), 403 se a pessoa não
    // participa do grupo.
    @Transactional(readOnly = true)
    public List<Recomendacao> recomendar(UUID grupoId, UUID encontroId) {
        Grupo grupo = grupoRepository.findById(grupoId).orElseThrow(() -> new GrupoNaoEncontradoException(grupoId));
        acesso.exigirParticipanteAceito(grupoId);                                          // 403

        Encontro emDestaque = null;
        if (encontroId != null) {
            emDestaque = encontroRepository.findById(encontroId)
                    .filter(encontro -> encontro.getGrupo().getId().equals(grupoId))
                    .orElseThrow(() -> new EncontroNaoEncontradoException(encontroId)); // 404
        }
        List<Encontro> encontros = encontroRepository.findByGrupoId(grupoId).stream()
                .sorted(Comparator.comparing(Encontro::getData)
                        .thenComparing(Encontro::getHorario, Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();
        List<Evento> eventos = eventoRepository.findByGrupoIdOrderByDataAscIdAsc(grupoId);
        LocalDate hoje = LocalDate.now(relogio);
        UUID usuarioId = acesso.usuarioId();
        Set<UUID> anotadosPeloUsuario = encontros.stream()
                .filter(encontro -> encontro.getAnotacoes().stream()
                        .anyMatch(anotacao -> anotacao.getAutor() != null && usuarioId != null
                                && usuarioId.equals(anotacao.getAutor().getId())))
                .map(Encontro::getId)
                .collect(Collectors.toSet());

        ContextoDeRecomendacao contexto = new ContextoDeRecomendacao(grupo, emDestaque, encontros, eventos, hoje,
                acesso.ehDono(grupoId), recorrenciaRepository.findByGrupoId(grupoId).orElse(null),
                usuarioId, anotadosPeloUsuario);

        // ponto variável: a aplicação escolhe; o núcleo limpa e limita o que ela devolver
        List<Recomendacao> geradas = gerar(contexto);
        return geradas == null ? List.of()
                : geradas.stream().filter(Objects::nonNull).limit(MAXIMO_RECOMENDACOES).toList();
    }

    // Gancho obrigatório: devolve as recomendações, da mais para a menos importante.
    protected abstract List<Recomendacao> gerar(ContextoDeRecomendacao contexto);
}
