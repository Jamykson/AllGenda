package com.allgenda.aplicacao.rpgenda;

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

import com.allgenda.aplicacao.rpgenda.model.Campanha;
import com.allgenda.aplicacao.rpgenda.model.Modalidade;
import com.allgenda.aplicacao.rpgenda.model.Sessao;
import com.allgenda.aplicacao.rpgenda.model.SessaoEspecial;
import com.allgenda.aplicacao.rpgenda.model.TipoSessaoEspecial;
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

// As regras do cronista, com "hoje" fixo em terça-feira, 2026-11-10.
class RecomendadorMesaRpgTest {

    private final UUID campanhaId = UUID.randomUUID();
    private final UUID eu = UUID.randomUUID();
    private AcessoAoGrupo acesso;
    private RecorrenciaRepository recorrencias;
    private RecomendadorMesaRpg recomendador;
    private Campanha campanha;
    private final List<Sessao> sessoes = new ArrayList<>();
    private final List<Evento> eventos = new ArrayList<>();

    @BeforeEach
    void setUp() {
        GrupoRepository grupos = mock(GrupoRepository.class);
        EncontroRepository encontros = mock(EncontroRepository.class);
        EventoRepository repositorioDeEventos = mock(EventoRepository.class);
        recorrencias = mock(RecorrenciaRepository.class);
        acesso = mock(AcessoAoGrupo.class);
        Clock relogio = Clock.fixed(Instant.parse("2026-11-10T15:00:00Z"), ZoneId.of("UTC"));
        recomendador = new RecomendadorMesaRpg(grupos, encontros, repositorioDeEventos, recorrencias, acesso, relogio);
        campanha = new Campanha();
        campanha.setNome("Strahd");
        ReflectionTestUtils.setField(campanha, "id", campanhaId);
        when(acesso.usuarioId()).thenReturn(eu);
        when(grupos.findById(campanhaId)).thenReturn(Optional.of(campanha));
        when(encontros.findByGrupoId(campanhaId)).thenAnswer(i -> new ArrayList<>(sessoes));
        when(repositorioDeEventos.findByGrupoIdOrderByDataAscIdAsc(campanhaId)).thenAnswer(i -> new ArrayList<>(eventos));
        when(recorrencias.findByGrupoId(campanhaId)).thenReturn(Optional.empty());
        when(encontros.findById(any(UUID.class))).thenAnswer(i ->
                sessoes.stream().filter(s -> s.getId().equals(i.getArgument(0))).map(s -> (Encontro) s).findFirst());
    }

    private Sessao sessao(String data, String titulo, String arco) {
        Sessao sessao = new Sessao();
        ReflectionTestUtils.setField(sessao, "id", UUID.randomUUID());
        sessao.setGrupo(campanha);
        sessao.setData(LocalDate.parse(data));
        sessao.setHorario("19:00");
        sessao.setTitulo(titulo);
        sessao.setModalidade(Modalidade.PRESENCIAL);
        sessao.setArco(arco);
        sessoes.add(sessao);
        return sessao;
    }

    private void anotar(Sessao sessao, VisibilidadeAnotacao visibilidade, boolean euMesmo) {
        Anotacao anotacao = new Anotacao();
        anotacao.setVisibilidade(visibilidade);
        if (euMesmo) {
            Usuario autor = new Usuario();
            ReflectionTestUtils.setField(autor, "id", eu);
            anotacao.setAutor(autor);
        }
        sessao.getAnotacoes().add(anotacao);
    }

    private List<Recomendacao> recomendar() {
        return recomendador.recomendar(campanhaId, null);
    }

    @Test
    void semNadaNaoRecomendaNada() {
        assertThat(recomendar()).isEmpty();
    }

    // regra 1

    @Test
    void relembraAUltimaSessaoDosUltimosSeteDiasQuandoOGrupoAnotou() {
        Sessao sessao = sessao("2026-11-05", "O Castelo", "Barovia");
        anotar(sessao, VisibilidadeAnotacao.GRUPO, false);
        anotar(sessao, VisibilidadeAnotacao.GRUPO, true); // já anotei: só a regra 3 deixa de valer, não a 1

        assertThat(recomendar()).singleElement().satisfies(r -> {
            assertThat(r.acao()).isEqualTo(AcaoSugerida.PERGUNTAR_AO_ASSISTENTE);
            assertThat(r.encontroId()).isEqualTo(sessao.getId());
            assertThat(r.texto()).isEqualTo(RecomendadorMesaRpg.TEXTO_RELEMBRAR_SESSAO);
            assertThat(r.pergunta()).contains("05/11/2026");
        });
    }

    @Test
    void naoRelembraSemAnotacaoDoGrupoComSessaoCanceladaOuForaDaJanela() {
        Sessao semAnotacao = sessao("2026-11-05", "A", "X");
        anotar(semAnotacao, VisibilidadeAnotacao.PRIVADA, false);   // privada não conta
        assertThat(recomendar()).isEmpty();

        sessoes.clear();
        Sessao cancelada = sessao("2026-11-05", "B", "X");
        anotar(cancelada, VisibilidadeAnotacao.GRUPO, false);
        cancelada.setCancelada(true);
        assertThat(recomendar()).isEmpty();

        sessoes.clear();
        Sessao antiga = sessao("2026-11-02", "C", "X");             // 8 dias atrás: fora da janela de 7
        anotar(antiga, VisibilidadeAnotacao.GRUPO, false);
        assertThat(recomendar()).isEmpty();

        sessoes.clear();
        Sessao limite = sessao("2026-11-03", "D", "X");             // 7 dias: ainda entra
        anotar(limite, VisibilidadeAnotacao.GRUPO, false);
        assertThat(recomendar()).hasSize(1);
    }

    @Test
    void sessaoFuturaNaoEntraNoRelembrar() {
        Sessao futura = sessao("2026-11-12", "Futura", "X");
        anotar(futura, VisibilidadeAnotacao.GRUPO, false);
        assertThat(recomendar()).isEmpty();
    }

    // regra 2

    private void recorrenciaNasQuintas() {
        Recorrencia recorrencia = new Recorrencia();
        recorrencia.setDiasSemana(Set.of(DiaSemana.QUI));
        recorrencia.setDataInicio(LocalDate.of(2026, 10, 1));
        recorrencia.setDataFim(LocalDate.of(2026, 12, 20));
        recorrencia.setFrequencia(FrequenciaRecorrencia.SEMANAL);
        when(recorrencias.findByGrupoId(campanhaId)).thenReturn(Optional.of(recorrencia));
    }

    @Test
    void mestreVeAProximaSessaoDaRecorrenciaQueAindaNaoFoiCriada() {
        recorrenciaNasQuintas();
        when(acesso.ehDono(campanhaId)).thenReturn(true);

        assertThat(recomendar()).singleElement().satisfies(r -> {
            assertThat(r.acao()).isEqualTo(AcaoSugerida.ABRIR_ENCONTRO);
            assertThat(r.data()).isEqualTo(LocalDate.of(2026, 11, 12));
            assertThat(r.encontroId()).isNull();
            assertThat(r.texto()).isEqualTo(RecomendadorMesaRpg.TEXTO_LEMBRAR_O_MESTRE);
        });
    }

    @Test
    void aSessaoJaCriadaOuUmAventureiroNaoGeramOLembreteDoMestre() {
        recorrenciaNasQuintas();
        when(acesso.ehDono(campanhaId)).thenReturn(false);
        assertThat(recomendar()).isEmpty();                          // aventureiro: nada

        when(acesso.ehDono(campanhaId)).thenReturn(true);
        sessao("2026-11-12", "Já criada", "X");
        assertThat(recomendar()).isEmpty();                          // já existe
    }

    // regra 3

    @Test
    void lembraDeAnotarASessaoRecenteQuandoEuAindaNaoAnotei() {
        Sessao sessao = sessao("2026-11-09", "Chegada", "Barovia");

        assertThat(recomendar()).singleElement().satisfies(r -> {
            assertThat(r.acao()).isEqualTo(AcaoSugerida.NENHUMA);
            assertThat(r.encontroId()).isEqualTo(sessao.getId());
            assertThat(r.texto()).isEqualTo(RecomendadorMesaRpg.TEXTO_LEMBRAR_DE_ANOTAR);
        });

        anotar(sessao, VisibilidadeAnotacao.PRIVADA, true); // anotei (mesmo em privado): o lembrete some
        assertThat(recomendar()).isEmpty();
    }

    @Test
    void oLembreteDeAnotarVaiParaTodosEUsaSoOsUltimosDoisDias() {
        sessao("2026-11-07", "Antiga", "X");                          // 3 dias: fora
        assertThat(recomendar()).isEmpty();
        sessoes.clear();
        sessao("2026-11-08", "No limite", "X");                      // 2 dias: entra
        assertThat(recomendar()).hasSize(1);
        sessoes.clear();
        sessao("2026-11-10", "Hoje", "X");                           // hoje conta
        assertThat(recomendar()).hasSize(1);
        sessoes.clear();
        sessao("2026-11-11", "Amanhã", "X");                         // ainda não aconteceu
        assertThat(recomendar()).isEmpty();
        sessoes.clear();
        Sessao cancelada = sessao("2026-11-09", "Cancelada", "X");
        cancelada.setCancelada(true);
        assertThat(recomendar()).isEmpty();
    }

    @Test
    void asTresRegrasJuntasSaemNaOrdemCerta() {
        recorrenciaNasQuintas();
        when(acesso.ehDono(campanhaId)).thenReturn(true);
        Sessao sessao = sessao("2026-11-09", "Chegada", "Barovia");
        anotar(sessao, VisibilidadeAnotacao.GRUPO, false);

        assertThat(recomendar()).extracting(Recomendacao::acao)
                .containsExactly(AcaoSugerida.PERGUNTAR_AO_ASSISTENTE, AcaoSugerida.ABRIR_ENCONTRO, AcaoSugerida.NENHUMA);
    }

    // regra 4

    private SessaoEspecial especial(String data, TipoSessaoEspecial tipo) {
        SessaoEspecial especial = new SessaoEspecial();
        especial.setGrupo(campanha);
        especial.setDescricao("Especial");
        especial.setData(LocalDate.parse(data));
        especial.setTipo(tipo);
        eventos.add(especial);
        return especial;
    }

    @Test
    void finalDeArcoProximoPedeOResumoDoArcoDaUltimaSessaoComum() {
        sessao("2026-10-20", "Antiga", "Barovia");
        Sessao ultima = sessao("2026-11-05", "Recente", "Vallaki");
        sessao("2026-11-12", "Futura", "Outro");                       // futura: não conta
        especial("2026-11-14", TipoSessaoEspecial.FINAL_DE_ARCO);

        assertThat(recomendar()).singleElement().satisfies(r -> {
            assertThat(r.acao()).isEqualTo(AcaoSugerida.PERGUNTAR_AO_ASSISTENTE);
            assertThat(r.encontroId()).isEqualTo(ultima.getId());      // o destaque do cronista é a última sessão
            assertThat(r.data()).isEqualTo(LocalDate.of(2026, 11, 14));
            assertThat(r.texto()).isEqualTo(RecomendadorMesaRpg.TEXTO_RESUMIR_ARCO);
            assertThat(r.pergunta()).contains("Vallaki");
        });
    }

    @Test
    void soOFinalDeArcoDentroDeSeteDiasEComSessaoRealizadaEntra() {
        sessao("2026-11-05", "Recente", "Vallaki");
        especial("2026-11-14", TipoSessaoEspecial.LUTA_COM_BOSS);       // outro tipo: ignorado
        assertThat(recomendar()).isEmpty();

        eventos.clear();
        especial("2026-11-18", TipoSessaoEspecial.FINAL_DE_ARCO);       // 8 dias: fora
        assertThat(recomendar()).isEmpty();

        eventos.clear();
        especial("2026-11-17", TipoSessaoEspecial.FINAL_DE_ARCO);       // 7 dias: entra
        assertThat(recomendar()).hasSize(1);

        eventos.clear();
        especial("2026-11-09", TipoSessaoEspecial.FINAL_DE_ARCO);       // já passou: ignorado
        assertThat(recomendar()).isEmpty();

        eventos.clear();
        sessoes.clear();                                                // nenhuma sessão realizada: sem arco
        especial("2026-11-14", TipoSessaoEspecial.FINAL_DE_ARCO);
        assertThat(recomendar()).isEmpty();
    }

    @Test
    void sessaoCanceladaNaoDefineOArcoAResumir() {
        sessao("2026-11-01", "Valida", "Barovia");
        Sessao cancelada = sessao("2026-11-05", "Cancelada", "Vallaki");
        cancelada.setCancelada(true);
        especial("2026-11-14", TipoSessaoEspecial.FINAL_DE_ARCO);

        assertThat(recomendar()).singleElement().satisfies(r -> assertThat(r.pergunta()).contains("Barovia"));
    }

    @Test
    void asQuatroRegrasJuntasRespeitamOLimiteDeQuatro() {
        recorrenciaNasQuintas();
        when(acesso.ehDono(campanhaId)).thenReturn(true);
        Sessao sessao = sessao("2026-11-09", "Chegada", "Barovia");
        anotar(sessao, VisibilidadeAnotacao.GRUPO, false);
        especial("2026-11-14", TipoSessaoEspecial.FINAL_DE_ARCO);

        assertThat(recomendar()).extracting(Recomendacao::acao).containsExactly(
                AcaoSugerida.PERGUNTAR_AO_ASSISTENTE, AcaoSugerida.ABRIR_ENCONTRO, AcaoSugerida.NENHUMA, AcaoSugerida.PERGUNTAR_AO_ASSISTENTE);
    }
}
