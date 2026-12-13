package com.allgenda.aplicacao.allgenda;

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

import com.allgenda.aplicacao.allgenda.model.Aula;
import com.allgenda.aplicacao.allgenda.model.Avaliacao;
import com.allgenda.aplicacao.allgenda.model.Disciplina;
import com.allgenda.aplicacao.allgenda.model.TipoAvaliacao;
import com.allgenda.framework.acesso.AcessoAoGrupo;
import com.allgenda.framework.model.Anotacao;
import com.allgenda.framework.model.DiaSemana;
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

// As quatro regras do AllGenda, com "hoje" fixo em terça-feira, 2026-11-10.
class RecomendadorAllGendaTest {

    private final UUID disciplinaId = UUID.randomUUID();
    private final UUID eu = UUID.randomUUID();
    private GrupoRepository grupos;
    private EncontroRepository encontros;
    private EventoRepository eventos;
    private RecorrenciaRepository recorrencias;
    private AcessoAoGrupo acesso;
    private RecomendadorAllGenda recomendador;
    private Disciplina disciplina;
    private final List<Aula> aulas = new ArrayList<>();
    private final List<Evento> avaliacoes = new ArrayList<>();

    @BeforeEach
    void setUp() {
        grupos = mock(GrupoRepository.class);
        encontros = mock(EncontroRepository.class);
        eventos = mock(EventoRepository.class);
        recorrencias = mock(RecorrenciaRepository.class);
        acesso = mock(AcessoAoGrupo.class);
        Clock relogio = Clock.fixed(Instant.parse("2026-11-10T15:00:00Z"), ZoneId.of("UTC"));
        recomendador = new RecomendadorAllGenda(grupos, encontros, eventos, recorrencias, acesso, relogio);
        disciplina = new Disciplina();
        disciplina.setNome("PDS");
        disciplina.setCodigo("DIM0138");
        ReflectionTestUtils.setField(disciplina, "id", disciplinaId);
        when(acesso.usuarioId()).thenReturn(eu);
        when(grupos.findById(disciplinaId)).thenReturn(Optional.of(disciplina));
        when(encontros.findByGrupoId(disciplinaId)).thenAnswer(i -> new ArrayList<>(aulas));
        when(eventos.findByGrupoIdOrderByDataAscIdAsc(disciplinaId)).thenAnswer(i -> new ArrayList<>(avaliacoes));
        when(recorrencias.findByGrupoId(disciplinaId)).thenReturn(Optional.empty());
        when(encontros.findById(any(UUID.class))).thenAnswer(i ->
                aulas.stream().filter(aula -> aula.getId().equals(i.getArgument(0))).map(aula -> (com.allgenda.framework.model.Encontro) aula).findFirst());
    }

    private Aula aula(String data, boolean comAnotacaoDoGrupo) {
        Aula aula = new Aula();
        ReflectionTestUtils.setField(aula, "id", UUID.randomUUID());
        aula.setGrupo(disciplina);
        aula.setData(LocalDate.parse(data));
        aula.setHorario("08:00");
        if (comAnotacaoDoGrupo) {
            anotar(aula, VisibilidadeAnotacao.GRUPO);
        }
        aulas.add(aula);
        return aula;
    }

    private void anotar(Aula aula, VisibilidadeAnotacao visibilidade) {
        Anotacao anotacao = new Anotacao();
        anotacao.setVisibilidade(visibilidade);
        aula.getAnotacoes().add(anotacao);
    }

    // anotação escrita pela pessoa que está pedindo as recomendações
    private void anotarComoEu(Aula aula, VisibilidadeAnotacao visibilidade) {
        Usuario autor = new Usuario();
        ReflectionTestUtils.setField(autor, "id", eu);
        Anotacao anotacao = new Anotacao();
        anotacao.setVisibilidade(visibilidade);
        anotacao.setAutor(autor);
        aula.getAnotacoes().add(anotacao);
    }

    private Avaliacao avaliacao(String data, TipoAvaliacao tipo, Integer peso) {
        Avaliacao avaliacao = new Avaliacao();
        avaliacao.setGrupo(disciplina);
        avaliacao.setDescricao("Prova 1");
        avaliacao.setData(LocalDate.parse(data));
        avaliacao.setTipo(tipo);
        avaliacao.setPeso(peso);
        avaliacoes.add(avaliacao);
        return avaliacao;
    }

    private List<Recomendacao> recomendar(UUID aulaEmDestaque) {
        return recomendador.recomendar(disciplinaId, aulaEmDestaque);
    }

    @Test
    void semNadaNaoRecomendaNada() {
        assertThat(recomendar(null)).isEmpty();
    }

    @Test
    void avaliacaoProximaVemComDiasPesoEPerguntaParaOAssistente() {
        avaliacao("2026-11-15", TipoAvaliacao.PROVA, 40);

        List<Recomendacao> resultado = recomendar(null);

        assertThat(resultado).hasSize(1);
        Recomendacao r = resultado.getFirst();
        assertThat(r.acao()).isEqualTo(AcaoSugerida.PERGUNTAR_AO_ASSISTENTE);
        assertThat(r.texto()).contains("Prova").contains("Prova 1").contains("é em 5 dias").contains("vale 40%");
        assertThat(r.pergunta()).contains("Prova 1").contains("15/11/2026");
        assertThat(r.data()).isEqualTo(LocalDate.of(2026, 11, 15));
    }

    @Test
    void avaliacaoDeHojeEDeAmanhaUsamPalavrasProprias() {
        avaliacao("2026-11-10", TipoAvaliacao.ENTREGA, null);
        assertThat(recomendar(null).getFirst().texto()).contains("Entrega").contains("é hoje").doesNotContain("vale");

        avaliacoes.clear();
        avaliacao("2026-11-11", TipoAvaliacao.PROVA, null);
        assertThat(recomendar(null).getFirst().texto()).contains("é amanhã");
    }

    @Test
    void avaliacaoPassadaOuMuitoDistanteNaoEntra() {
        avaliacao("2026-11-09", TipoAvaliacao.PROVA, null);   // já passou
        assertThat(recomendar(null)).isEmpty();
        avaliacoes.clear();
        avaliacao("2026-11-25", TipoAvaliacao.PROVA, null);   // 15 dias: fora da janela de 14
        assertThat(recomendar(null)).isEmpty();
        avaliacoes.clear();
        avaliacao("2026-11-24", TipoAvaliacao.PROVA, null);   // 14 dias: ainda entra
        assertThat(recomendar(null)).hasSize(1);
    }

    @Test
    void soAMaisProximaDasAvaliacoesFuturasEConsiderada() {
        avaliacao("2026-11-08", TipoAvaliacao.PROVA, null);   // passada: ignorada
        avaliacao("2026-11-12", TipoAvaliacao.ENTREGA, null);
        avaliacao("2026-11-13", TipoAvaliacao.PROVA, null);

        assertThat(recomendar(null)).singleElement().satisfies(r -> assertThat(r.data()).isEqualTo(LocalDate.of(2026, 11, 12)));
    }

    @Test
    void aulaEmDestaqueQueJaAconteceuELembraAPessoaQueAindaNaoAnotou() {
        Aula aula = aula("2026-11-09", true); // o grupo tem anotação, mas de outra pessoa

        List<Recomendacao> resultado = recomendar(aula.getId());

        assertThat(resultado).first().satisfies(r -> {
            assertThat(r.acao()).isEqualTo(AcaoSugerida.NENHUMA);
            assertThat(r.texto()).startsWith("Você ainda não anotou esta aula");
            assertThat(r.encontroId()).isEqualTo(aula.getId());
        });
    }

    @Test
    void quemJaAnotouNaAulaNaoRecebeOLembrete() {
        Aula doGrupo = aula("2026-11-09", false);
        anotarComoEu(doGrupo, VisibilidadeAnotacao.GRUPO);
        assertThat(recomendar(doGrupo.getId())).extracting(Recomendacao::texto).noneMatch(t -> t.startsWith("Você ainda não anotou"));

        aulas.clear();
        Aula privada = aula("2026-11-09", false);
        anotarComoEu(privada, VisibilidadeAnotacao.PRIVADA); // a anotação privada também conta: é minha
        assertThat(recomendar(privada.getId())).extracting(Recomendacao::texto).noneMatch(t -> t.startsWith("Você ainda não anotou"));
    }

    @Test
    void lembreteDeAnotarNaoVaiParaAulaFuturaOuCancelada() {
        Aula futura = aula("2026-11-12", false);
        assertThat(recomendar(futura.getId())).extracting(Recomendacao::texto).noneMatch(t -> t.startsWith("Você ainda não anotou"));

        aulas.clear();
        Aula cancelada = aula("2026-11-09", false);
        cancelada.setCancelada(true);
        assertThat(recomendar(cancelada.getId())).isEmpty();
    }

    @Test
    void aulaDeHojeTambemLembraDeAnotar() {
        Aula hoje = aula("2026-11-10", false);

        assertThat(recomendar(hoje.getId())).extracting(Recomendacao::acao).contains(AcaoSugerida.NENHUMA);
    }

    @Test
    void revisarAulaEscolheAUltimaQueJaPassouEQueTemAnotacoesDoGrupo() {
        aula("2026-11-02", true);
        Aula maisRecenteComAnotacao = aula("2026-11-05", true);
        maisRecenteComAnotacao.setTopico("Strategy");
        aula("2026-11-09", false);                       // mais recente, mas sem anotações
        Aula cancelada = aula("2026-11-08", true);
        cancelada.setCancelada(true);

        List<Recomendacao> resultado = recomendar(null);

        assertThat(resultado).singleElement().satisfies(r -> {
            assertThat(r.acao()).isEqualTo(AcaoSugerida.PERGUNTAR_AO_ASSISTENTE);
            assertThat(r.encontroId()).isEqualTo(maisRecenteComAnotacao.getId());
            assertThat(r.texto()).contains("05/11").contains("Strategy");
            assertThat(r.pergunta()).contains("05/11/2026");
        });
    }

    @Test
    void membroVeAProximaAulaJaCriadaEDonoSemRecorrenciaTambem() {
        Aula proxima = aula("2026-11-12", false);
        aula("2026-11-19", false);

        for (boolean dono : new boolean[] {false, true}) {
            when(acesso.ehDono(disciplinaId)).thenReturn(dono);
            assertThat(recomendar(null)).singleElement().satisfies(r -> {
                assertThat(r.acao()).isEqualTo(AcaoSugerida.ABRIR_ENCONTRO);
                assertThat(r.encontroId()).isEqualTo(proxima.getId());
                assertThat(r.texto()).contains("12/11");
            });
        }
    }

    @Test
    void aProximaAulaNaoRepeteAAulaEmDestaque() {
        Aula emDestaque = aula("2026-11-12", false);

        assertThat(recomendar(emDestaque.getId())).isEmpty();
    }

    @Test
    void donoVeAProximaAulaDaRecorrenciaQueAindaNaoFoiCriada() {
        when(acesso.ehDono(disciplinaId)).thenReturn(true);
        Recorrencia recorrencia = new Recorrencia();
        recorrencia.setDiasSemana(Set.of(DiaSemana.QUI));
        recorrencia.setDataInicio(LocalDate.of(2026, 10, 1));
        recorrencia.setDataFim(LocalDate.of(2026, 12, 20));
        recorrencia.setFrequencia(FrequenciaRecorrencia.SEMANAL);
        when(recorrencias.findByGrupoId(disciplinaId)).thenReturn(Optional.of(recorrencia));

        // quinta 12/11 ainda não existe: o dono é convidado a criá-la, com a data indicada e sem id de encontro
        assertThat(recomendar(null)).singleElement().satisfies(r -> {
            assertThat(r.acao()).isEqualTo(AcaoSugerida.ABRIR_ENCONTRO);
            assertThat(r.encontroId()).isNull();
            assertThat(r.data()).isEqualTo(LocalDate.of(2026, 11, 12));
            assertThat(r.texto()).contains("12/11").contains("Crie a aula");
        });

        // um membro não é convidado a criar: não há aula criada para ele ver
        when(acesso.ehDono(disciplinaId)).thenReturn(false);
        assertThat(recomendar(null)).isEmpty();

        // depois que o dono cria a aula, a recomendação passa a ser abrir a aula criada
        Aula criada = aula("2026-11-12", false);
        when(acesso.ehDono(disciplinaId)).thenReturn(true);
        assertThat(recomendar(null)).singleElement().satisfies(r -> assertThat(r.encontroId()).isEqualTo(criada.getId()));
    }

    @Test
    void aRecorrenciaSoValeParaOsProximosSeteDias() {
        when(acesso.ehDono(disciplinaId)).thenReturn(true);
        Recorrencia recorrencia = new Recorrencia();
        recorrencia.setDiasSemana(Set.of(DiaSemana.QUI));
        recorrencia.setDataInicio(LocalDate.of(2026, 10, 8));
        recorrencia.setDataFim(LocalDate.of(2026, 12, 20));
        recorrencia.setFrequencia(FrequenciaRecorrencia.QUINZENAL); // semana 0 começa em 04/10: a semana de 12/11 é a 5 (ímpar)
        when(recorrencias.findByGrupoId(disciplinaId)).thenReturn(Optional.of(recorrencia));

        // a quinta 12/11 não ocorre (semana ímpar) e a 19/11 está a 9 dias: nada a sugerir
        assertThat(recomendar(null)).isEmpty();
    }

    @Test
    void asQuatroRegrasJuntasSaemNaOrdemCombinada() {
        when(acesso.ehDono(disciplinaId)).thenReturn(false);
        avaliacao("2026-11-13", TipoAvaliacao.PROVA, null);
        Aula revisada = aula("2026-11-05", true);
        Aula emDestaque = aula("2026-11-09", false);
        Aula proxima = aula("2026-11-12", false);

        List<Recomendacao> resultado = recomendar(emDestaque.getId());

        assertThat(resultado).hasSize(4);
        assertThat(resultado).extracting(Recomendacao::acao).containsExactly(AcaoSugerida.PERGUNTAR_AO_ASSISTENTE,
                AcaoSugerida.NENHUMA, AcaoSugerida.PERGUNTAR_AO_ASSISTENTE, AcaoSugerida.ABRIR_ENCONTRO);
        assertThat(resultado.get(1).encontroId()).isEqualTo(emDestaque.getId());
        assertThat(resultado.get(2).encontroId()).isEqualTo(revisada.getId());
        assertThat(resultado.get(3).encontroId()).isEqualTo(proxima.getId());
    }
}
