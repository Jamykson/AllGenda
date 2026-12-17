package com.allgenda.aplicacao.tatamebook;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import com.allgenda.aplicacao.tatamebook.model.EventoTatame;
import com.allgenda.aplicacao.tatamebook.model.Modalidade;
import com.allgenda.aplicacao.tatamebook.model.TipoEvento;
import com.allgenda.aplicacao.tatamebook.model.Treino;
import com.allgenda.aplicacao.tatamebook.model.Turma;
import com.allgenda.framework.acesso.AcessoAoGrupo;
import com.allgenda.framework.model.Anotacao;
import com.allgenda.framework.model.DiaSemana;
import com.allgenda.framework.model.Encontro;
import com.allgenda.framework.model.Evento;
import com.allgenda.framework.model.FrequenciaRecorrencia;
import com.allgenda.framework.model.Recorrencia;
import com.allgenda.framework.model.Usuario;
import com.allgenda.framework.model.VisibilidadeAnotacao;
import com.allgenda.framework.recomendacao.AcaoSugerida;
import com.allgenda.framework.recomendacao.Recomendacao;
import com.allgenda.framework.repository.EncontroRepository;
import com.allgenda.framework.repository.EventoRepository;
import com.allgenda.framework.repository.GrupoRepository;
import com.allgenda.framework.repository.RecorrenciaRepository;

// As regras da turma, com "hoje" fixo em terça-feira, 2026-11-10.
class RecomendadorTatameBookTest {

    private final UUID turmaId = UUID.randomUUID();
    private final UUID eu = UUID.randomUUID();
    private AcessoAoGrupo acesso;
    private RecorrenciaRepository recorrencias;
    private RecomendadorTatameBook recomendador;
    private Turma turma;
    private final List<Treino> treinos = new ArrayList<>();
    private final List<Evento> eventos = new ArrayList<>();

    @BeforeEach
    void setUp() {
        GrupoRepository grupos = mock(GrupoRepository.class);
        EncontroRepository encontros = mock(EncontroRepository.class);
        EventoRepository repositorioDeEventos = mock(EventoRepository.class);
        recorrencias = mock(RecorrenciaRepository.class);
        acesso = mock(AcessoAoGrupo.class);
        Clock relogio = Clock.fixed(Instant.parse("2026-11-10T15:00:00Z"), ZoneId.of("UTC"));
        recomendador = new RecomendadorTatameBook(grupos, encontros, repositorioDeEventos, recorrencias, acesso, relogio);
        turma = new Turma();
        turma.setNome("Turma da noite");
        turma.setModalidade(Modalidade.JIU_JITSU);
        ReflectionTestUtils.setField(turma, "id", turmaId);
        when(acesso.usuarioId()).thenReturn(eu);
        when(grupos.findById(turmaId)).thenReturn(Optional.of(turma));
        when(encontros.findByGrupoId(turmaId)).thenAnswer(i -> new ArrayList<>(treinos));
        when(repositorioDeEventos.findByGrupoIdOrderByDataAscIdAsc(turmaId)).thenAnswer(i -> new ArrayList<>(eventos));
        when(recorrencias.findByGrupoId(turmaId)).thenReturn(Optional.empty());
        when(encontros.findById(any(UUID.class))).thenAnswer(i ->
                treinos.stream().filter(t -> t.getId().equals(i.getArgument(0))).map(t -> (Encontro) t).findFirst());
    }

    private Treino treino(String data, String tema) {
        Treino treino = new Treino();
        ReflectionTestUtils.setField(treino, "id", UUID.randomUUID());
        treino.setGrupo(turma);
        treino.setData(LocalDate.parse(data));
        treino.setHorario("19:00");
        treino.setTema(tema);
        treinos.add(treino);
        return treino;
    }

    private void anotar(Treino treino, VisibilidadeAnotacao visibilidade, boolean euMesmo) {
        Anotacao anotacao = new Anotacao();
        anotacao.setVisibilidade(visibilidade);
        if (euMesmo) {
            Usuario autor = new Usuario();
            ReflectionTestUtils.setField(autor, "id", eu);
            anotacao.setAutor(autor);
        }
        treino.getAnotacoes().add(anotacao);
    }

    private EventoTatame evento(String data, TipoEvento tipo) {
        EventoTatame evento = new EventoTatame();
        evento.setGrupo(turma);
        evento.setDescricao("Copa Potiguar");
        evento.setData(LocalDate.parse(data));
        evento.setTipo(tipo);
        eventos.add(evento);
        return evento;
    }

    private List<Recomendacao> recomendar() {
        return recomendador.recomendar(turmaId, null);
    }

    private List<Recomendacao> recomendarNaPaginaDe(Treino treino) {
        return recomendador.recomendar(turmaId, treino.getId());
    }

    @Test
    void semNadaNaoRecomendaNada() {
        assertThat(recomendar()).isEmpty();
    }

    // regra 1: evento próximo

    @Test
    void exameDeGraduacaoProximoPedeUmRoteiroDeRevisao() {
        evento("2026-11-16", TipoEvento.EXAME_DE_GRADUACAO);

        assertThat(recomendar()).singleElement().satisfies(r -> {
            assertThat(r.acao()).isEqualTo(AcaoSugerida.PERGUNTAR_AO_ASSISTENTE);
            assertThat(r.data()).isEqualTo(LocalDate.of(2026, 11, 16));
            assertThat(r.encontroId()).isNull();
            assertThat(r.texto()).contains("Exame de graduação", "Copa Potiguar", "é em 6 dias", "técnicas");
            assertThat(r.pergunta()).contains("roteiro de revisão", "16/11/2026");
        });
    }

    @Test
    void campeonatoEApresentacaoTemPerguntaPropriaEOsOutrosTiposSoAvisam() {
        evento("2026-11-11", TipoEvento.CAMPEONATO);
        assertThat(recomendar()).singleElement().satisfies(r -> {
            assertThat(r.acao()).isEqualTo(AcaoSugerida.PERGUNTAR_AO_ASSISTENTE);
            assertThat(r.texto()).contains("é amanhã");
            assertThat(r.pergunta()).contains("sparring");
        });

        eventos.clear();
        evento("2026-11-10", TipoEvento.APRESENTACAO);
        assertThat(recomendar()).singleElement().satisfies(r -> {
            assertThat(r.texto()).contains("é hoje");
            assertThat(r.pergunta()).contains("katas");
        });

        eventos.clear();
        evento("2026-11-13", TipoEvento.SEMINARIO);
        assertThat(recomendar()).singleElement().satisfies(r -> {
            assertThat(r.acao()).isEqualTo(AcaoSugerida.NENHUMA);
            assertThat(r.texto()).contains("Seminário", "é em 3 dias");
            assertThat(r.pergunta()).isNull();
        });
    }

    @Test
    void soOEventoMaisProximoDentroDeQuatorzeDiasEntra() {
        evento("2026-11-25", TipoEvento.EXAME_DE_GRADUACAO);           // 15 dias: fora
        assertThat(recomendar()).isEmpty();

        eventos.clear();
        evento("2026-11-09", TipoEvento.CAMPEONATO);                    // já passou: ignorado
        evento("2026-11-24", TipoEvento.EXAME_DE_GRADUACAO);           // 14 dias: entra
        assertThat(recomendar()).singleElement().satisfies(r -> assertThat(r.texto()).contains("Exame"));

        eventos.clear();
        evento("2026-11-12", TipoEvento.SEM_TREINO);                    // o mais próximo vence, mesmo informativo
        evento("2026-11-14", TipoEvento.EXAME_DE_GRADUACAO);
        assertThat(recomendar()).singleElement().satisfies(r -> assertThat(r.texto()).startsWith("Dia sem treino"));
    }

    // regra 2: tema repetido

    @Test
    void naPaginaDoTreinoLembraOTreinoAnteriorComOMesmoTemaEAnotacoesDoGrupo() {
        Treino anterior = treino("2026-10-20", "Passagem de guarda");
        anotar(anterior, VisibilidadeAnotacao.GRUPO, false);
        Treino atual = treino("2026-11-12", "  passagem  DE guarda ");

        assertThat(recomendarNaPaginaDe(atual)).singleElement().satisfies(r -> {
            assertThat(r.acao()).isEqualTo(AcaoSugerida.PERGUNTAR_AO_ASSISTENTE);
            assertThat(r.encontroId()).isEqualTo(anterior.getId());
            assertThat(r.data()).isEqualTo(LocalDate.of(2026, 10, 20));
            assertThat(r.texto()).contains("Passagem de guarda", "20/10");
            assertThat(r.pergunta()).contains("20/10/2026");
        });
    }

    @Test
    void naPaginaDaTurmaUsaOProximoTreinoCriado() {
        Treino anterior = treino("2026-10-20", "Raspagem");
        anotar(anterior, VisibilidadeAnotacao.GRUPO, false);
        treino("2026-11-12", "Raspagem");

        assertThat(recomendar()).singleElement().satisfies(r -> assertThat(r.encontroId()).isEqualTo(anterior.getId()));
    }

    @Test
    void temaPadraoSemAnotacaoDoGrupoOuCanceladoNaoContam() {
        Treino padrao = treino("2026-10-20", "Treino");
        anotar(padrao, VisibilidadeAnotacao.GRUPO, false);
        assertThat(recomendarNaPaginaDe(treino("2026-11-12", ""))).isEmpty();    // "Treino" é o padrão

        treinos.clear();
        Treino soPrivada = treino("2026-10-20", "Armlock");
        anotar(soPrivada, VisibilidadeAnotacao.PRIVADA, false);
        assertThat(recomendarNaPaginaDe(treino("2026-11-12", "Armlock"))).isEmpty();

        treinos.clear();
        Treino cancelado = treino("2026-10-20", "Armlock");
        anotar(cancelado, VisibilidadeAnotacao.GRUPO, false);
        cancelado.setCancelada(true);
        assertThat(recomendarNaPaginaDe(treino("2026-11-12", "Armlock"))).isEmpty();

        treinos.clear();
        Treino outroTema = treino("2026-10-20", "Kimura");
        anotar(outroTema, VisibilidadeAnotacao.GRUPO, false);
        assertThat(recomendarNaPaginaDe(treino("2026-11-12", "Armlock"))).isEmpty();
    }

    @Test
    void escolheOTreinoAnteriorMaisRecenteEIgnoraOsPosteriores() {
        Treino velho = treino("2026-09-01", "Armlock");
        anotar(velho, VisibilidadeAnotacao.GRUPO, false);
        Treino recente = treino("2026-10-20", "Armlock");
        anotar(recente, VisibilidadeAnotacao.GRUPO, false);
        Treino atual = treino("2026-11-12", "Armlock");
        Treino depois = treino("2026-12-01", "Armlock");
        anotar(depois, VisibilidadeAnotacao.GRUPO, false);

        assertThat(recomendarNaPaginaDe(atual)).singleElement().satisfies(r -> assertThat(r.encontroId()).isEqualTo(recente.getId()));
    }

    // regra 3: anotar o treino

    @Test
    void lembraDeAnotarOTreinoRecenteQuandoEuAindaNaoAnotei() {
        Treino treino = treino("2026-11-09", "Treino");

        assertThat(recomendar()).singleElement().satisfies(r -> {
            assertThat(r.acao()).isEqualTo(AcaoSugerida.NENHUMA);
            assertThat(r.encontroId()).isEqualTo(treino.getId());
            assertThat(r.texto()).contains("09/11");
        });

        anotar(treino, VisibilidadeAnotacao.PRIVADA, true); // anotei (mesmo em privado): o lembrete some
        assertThat(recomendar()).isEmpty();
    }

    @Test
    void oLembreteDeAnotarUsaSoOsUltimosDoisDias() {
        treino("2026-11-07", "Treino");                         // 3 dias: fora
        assertThat(recomendar()).isEmpty();
        treinos.clear();
        treino("2026-11-08", "Treino");                         // 2 dias: entra
        assertThat(recomendar()).hasSize(1);
        treinos.clear();
        Treino cancelado = treino("2026-11-09", "Treino");
        cancelado.setCancelada(true);
        assertThat(recomendar()).isEmpty();
    }

    // regra 4: criar o treino

    private void recorrenciaNasQuintas() {
        Recorrencia recorrencia = new Recorrencia();
        recorrencia.setDiasSemana(Set.of(DiaSemana.QUI));
        recorrencia.setDataInicio(LocalDate.of(2026, 10, 1));
        recorrencia.setDataFim(LocalDate.of(2026, 12, 20));
        recorrencia.setFrequencia(FrequenciaRecorrencia.SEMANAL);
        when(recorrencias.findByGrupoId(turmaId)).thenReturn(Optional.of(recorrencia));
    }

    @Test
    void professorVeOProximoTreinoDaRecorrenciaQueAindaNaoFoiCriado() {
        recorrenciaNasQuintas();
        when(acesso.ehDono(turmaId)).thenReturn(true);

        assertThat(recomendar()).singleElement().satisfies(r -> {
            assertThat(r.acao()).isEqualTo(AcaoSugerida.ABRIR_ENCONTRO);
            assertThat(r.data()).isEqualTo(LocalDate.of(2026, 11, 12));
            assertThat(r.encontroId()).isNull();
            assertThat(r.texto()).contains("12/11", "ainda não foi criado");
        });

        when(acesso.ehDono(turmaId)).thenReturn(false);
        assertThat(recomendar()).isEmpty();                     // aluno: nada
    }

    @Test
    void asQuatroRegrasJuntasSaemNaOrdemCerta() {
        recorrenciaNasQuintas();
        when(acesso.ehDono(turmaId)).thenReturn(true);
        evento("2026-11-16", TipoEvento.EXAME_DE_GRADUACAO);
        Treino anterior = treino("2026-10-20", "Armlock");
        anotar(anterior, VisibilidadeAnotacao.GRUPO, false);
        Treino ontem = treino("2026-11-09", "Armlock");

        assertThat(recomendarNaPaginaDe(ontem)).extracting(Recomendacao::acao).containsExactly(
                AcaoSugerida.PERGUNTAR_AO_ASSISTENTE, AcaoSugerida.PERGUNTAR_AO_ASSISTENTE, AcaoSugerida.NENHUMA, AcaoSugerida.ABRIR_ENCONTRO);
    }
}
