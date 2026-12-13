package com.allgenda.framework.recomendacao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import com.allgenda.framework.acesso.AcessoAoGrupo;
import com.allgenda.framework.exception.AcessoNegadoException;
import com.allgenda.framework.exception.EncontroNaoEncontradoException;
import com.allgenda.framework.exception.GrupoNaoEncontradoException;
import com.allgenda.framework.model.Encontro;
import com.allgenda.framework.model.Anotacao;
import com.allgenda.framework.model.Grupo;
import com.allgenda.framework.model.Recorrencia;
import com.allgenda.framework.model.Usuario;
import com.allgenda.framework.repository.EncontroRepository;
import com.allgenda.framework.repository.EventoRepository;
import com.allgenda.framework.repository.GrupoRepository;
import com.allgenda.framework.repository.RecorrenciaRepository;

// O fluxo fixo do Recomendador (acesso, dados do grupo, limpeza do resultado) com uma subclasse de teste.
class RecomendadorTest {

    static class GrupoDeTeste extends Grupo {
    }

    static class EncontroDeTeste extends Encontro {
    }

    // guarda o contexto que recebeu e devolve a lista que o teste pedir
    static class RecomendadorDeTeste extends Recomendador {
        ContextoDeRecomendacao recebido;
        List<Recomendacao> aDevolver = List.of();

        RecomendadorDeTeste(GrupoRepository g, EncontroRepository e, EventoRepository v, RecorrenciaRepository r,
                            AcessoAoGrupo a, Clock c) {
            super(g, e, v, r, a, c);
        }

        @Override
        protected List<Recomendacao> gerar(ContextoDeRecomendacao contexto) {
            recebido = contexto;
            return aDevolver;
        }
    }

    private final UUID grupoId = UUID.randomUUID();
    private GrupoRepository grupos;
    private EncontroRepository encontros;
    private EventoRepository eventos;
    private RecorrenciaRepository recorrencias;
    private AcessoAoGrupo acesso;
    private RecomendadorDeTeste recomendador;
    private Grupo grupo;

    @BeforeEach
    void setUp() {
        grupos = mock(GrupoRepository.class);
        encontros = mock(EncontroRepository.class);
        eventos = mock(EventoRepository.class);
        recorrencias = mock(RecorrenciaRepository.class);
        acesso = mock(AcessoAoGrupo.class);
        Clock relogio = Clock.fixed(Instant.parse("2026-11-10T15:00:00Z"), ZoneId.of("UTC"));
        recomendador = new RecomendadorDeTeste(grupos, encontros, eventos, recorrencias, acesso, relogio);
        grupo = new GrupoDeTeste();
        ReflectionTestUtils.setField(grupo, "id", grupoId);
        when(grupos.findById(grupoId)).thenReturn(Optional.of(grupo));
        when(recorrencias.findByGrupoId(grupoId)).thenReturn(Optional.empty());
    }

    private Encontro encontro(UUID id, Grupo doGrupo, LocalDate data, String horario) {
        Encontro encontro = new EncontroDeTeste();
        ReflectionTestUtils.setField(encontro, "id", id);
        encontro.setGrupo(doGrupo);
        encontro.setData(data);
        encontro.setHorario(horario);
        return encontro;
    }

    private static Recomendacao recomendacao(String texto) {
        return new Recomendacao(texto, AcaoSugerida.NENHUMA, null, null, null);
    }

    @Test
    void entregaAoGanchoOContextoDoGrupoComHojeDonoRecorrenciaEEncontrosOrdenados() {
        Encontro depois = encontro(UUID.randomUUID(), grupo, LocalDate.of(2026, 11, 20), "08:00");
        Encontro antesTarde = encontro(UUID.randomUUID(), grupo, LocalDate.of(2026, 11, 3), "10:00");
        Encontro antesCedo = encontro(UUID.randomUUID(), grupo, LocalDate.of(2026, 11, 3), "08:00");
        when(encontros.findByGrupoId(grupoId)).thenReturn(List.of(depois, antesTarde, antesCedo));
        when(acesso.ehDono(grupoId)).thenReturn(true);
        Recorrencia recorrencia = new Recorrencia();
        when(recorrencias.findByGrupoId(grupoId)).thenReturn(Optional.of(recorrencia));

        recomendador.recomendar(grupoId, null);

        ContextoDeRecomendacao contexto = recomendador.recebido;
        assertThat(contexto.grupo()).isSameAs(grupo);
        assertThat(contexto.encontroEmDestaque()).isNull();
        assertThat(contexto.encontros()).containsExactly(antesCedo, antesTarde, depois);
        assertThat(contexto.hoje()).isEqualTo(LocalDate.of(2026, 11, 10));
        assertThat(contexto.usuarioEhDono()).isTrue();
        assertThat(contexto.recorrencia()).isSameAs(recorrencia);
    }

    @Test
    void contextoSabeEmQuaisEncontrosAPessoaQuePerguntouJaAnotou() {
        UUID eu = UUID.randomUUID();
        UUID colega = UUID.randomUUID();
        Encontro comAnotacaoMinha = encontro(UUID.randomUUID(), grupo, LocalDate.of(2026, 11, 3), "08:00");
        Encontro soDoColega = encontro(UUID.randomUUID(), grupo, LocalDate.of(2026, 11, 4), "08:00");
        Encontro semAnotacoes = encontro(UUID.randomUUID(), grupo, LocalDate.of(2026, 11, 5), "08:00");
        comAnotacaoMinha.getAnotacoes().add(anotacaoDe(colega));
        comAnotacaoMinha.getAnotacoes().add(anotacaoDe(eu));
        soDoColega.getAnotacoes().add(anotacaoDe(colega));
        when(encontros.findByGrupoId(grupoId)).thenReturn(List.of(comAnotacaoMinha, soDoColega, semAnotacoes));
        when(acesso.usuarioId()).thenReturn(eu);

        recomendador.recomendar(grupoId, null);

        ContextoDeRecomendacao contexto = recomendador.recebido;
        assertThat(contexto.usuarioId()).isEqualTo(eu);
        assertThat(contexto.usuarioJaAnotou(comAnotacaoMinha)).isTrue();
        assertThat(contexto.usuarioJaAnotou(soDoColega)).isFalse();
        assertThat(contexto.usuarioJaAnotou(semAnotacoes)).isFalse();
    }

    private static Anotacao anotacaoDe(UUID autorId) {
        Usuario autor = new Usuario();
        ReflectionTestUtils.setField(autor, "id", autorId);
        Anotacao anotacao = new Anotacao();
        anotacao.setAutor(autor);
        return anotacao;
    }

    @Test
    void encontroEmDestaqueDoMesmoGrupoVaiNoContexto() {
        UUID encontroId = UUID.randomUUID();
        Encontro encontro = encontro(encontroId, grupo, LocalDate.of(2026, 11, 3), "08:00");
        when(encontros.findById(encontroId)).thenReturn(Optional.of(encontro));

        recomendador.recomendar(grupoId, encontroId);

        assertThat(recomendador.recebido.encontroEmDestaque()).isSameAs(encontro);
        assertThat(recomendador.recebido.usuarioEhDono()).isFalse();
    }

    @Test
    void encontroDeOutroGrupoOuInexistenteDa404() {
        UUID deOutroGrupo = UUID.randomUUID();
        Grupo outro = new GrupoDeTeste();
        ReflectionTestUtils.setField(outro, "id", UUID.randomUUID());
        when(encontros.findById(deOutroGrupo)).thenReturn(Optional.of(encontro(deOutroGrupo, outro, LocalDate.of(2026, 11, 3), null)));

        assertThatThrownBy(() -> recomendador.recomendar(grupoId, deOutroGrupo)).isInstanceOf(EncontroNaoEncontradoException.class);
        assertThatThrownBy(() -> recomendador.recomendar(grupoId, UUID.randomUUID())).isInstanceOf(EncontroNaoEncontradoException.class);
        assertThat(recomendador.recebido).isNull();
    }

    @Test
    void grupoInexistenteDa404() {
        UUID outroId = UUID.randomUUID();
        when(grupos.findById(outroId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> recomendador.recomendar(outroId, null)).isInstanceOf(GrupoNaoEncontradoException.class);
    }

    @Test
    void quemNaoParticipaDa403SemChamarOGancho() {
        doThrow(new AcessoNegadoException("sem acesso")).when(acesso).exigirParticipanteAceito(grupoId);

        assertThatThrownBy(() -> recomendador.recomendar(grupoId, null)).isInstanceOf(AcessoNegadoException.class);

        assertThat(recomendador.recebido).isNull();
        verify(encontros, never()).findByGrupoId(grupoId);
    }

    @Test
    void oNucleoTiraNulosELimitaAQuatroMantendoAOrdem() {
        List<Recomendacao> muitas = new ArrayList<>();
        muitas.add(null);
        for (int i = 1; i <= 6; i++) {
            muitas.add(recomendacao("R" + i));
            if (i == 2) {
                muitas.add(null);
            }
        }
        recomendador.aDevolver = muitas;

        List<Recomendacao> resultado = recomendador.recomendar(grupoId, null);

        assertThat(resultado).extracting(Recomendacao::texto).containsExactly("R1", "R2", "R3", "R4");
    }

    @Test
    void ganchoQueDevolveNuloViraListaVazia() {
        recomendador.aDevolver = null;

        assertThat(recomendador.recomendar(grupoId, null)).isEmpty();
    }
}
