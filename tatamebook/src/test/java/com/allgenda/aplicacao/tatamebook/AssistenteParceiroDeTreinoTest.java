package com.allgenda.aplicacao.tatamebook;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import com.allgenda.aplicacao.tatamebook.model.Modalidade;
import com.allgenda.aplicacao.tatamebook.model.TipoTreino;
import com.allgenda.aplicacao.tatamebook.model.Treino;
import com.allgenda.aplicacao.tatamebook.model.Turma;
import com.allgenda.framework.acesso.AcessoAoGrupo;
import com.allgenda.framework.assistente.ContextoDoAssistente;
import com.allgenda.framework.assistente.LimitePerguntasAssistente;
import com.allgenda.framework.assistente.ModeloDeLinguagem;
import com.allgenda.framework.model.Anotacao;
import com.allgenda.framework.model.ImagemEncontro;
import com.allgenda.framework.repository.AnotacaoRepository;
import com.allgenda.framework.repository.EncontroRepository;
import com.allgenda.framework.repository.GrupoRepository;
import com.allgenda.framework.repository.ImagemEncontroRepository;
import com.allgenda.framework.service.ArmazenamentoService;
import com.allgenda.framework.service.ReducaoDeImagem;
import com.allgenda.framework.service.UsuarioAutenticado;

// Os dois ganchos do parceiro de treino: a persona (instrucoes) e o filtro por tempo (selecionarContexto),
// com "hoje" fixo em 2026-11-30.
class AssistenteParceiroDeTreinoTest {

    private AssistenteParceiroDeTreino parceiro;
    private Turma turma;

    @BeforeEach
    void setUp() {
        Clock relogio = Clock.fixed(Instant.parse("2026-11-30T15:00:00Z"), ZoneId.of("UTC"));
        parceiro = new AssistenteParceiroDeTreino(mock(EncontroRepository.class), mock(GrupoRepository.class),
                mock(AnotacaoRepository.class), mock(ImagemEncontroRepository.class), mock(AcessoAoGrupo.class),
                mock(ArmazenamentoService.class), mock(ReducaoDeImagem.class), mock(ModeloDeLinguagem.class),
                mock(LimitePerguntasAssistente.class), mock(UsuarioAutenticado.class), relogio, 10, 1000);
        turma = new Turma();
        turma.setNome("Turma da noite");
        turma.setModalidade(Modalidade.JIU_JITSU);
    }

    private Treino treino(String data, String tema) {
        Treino treino = new Treino();
        ReflectionTestUtils.setField(treino, "id", UUID.randomUUID());
        treino.setGrupo(turma);
        treino.setData(LocalDate.parse(data));
        treino.setTema(tema);
        return treino;
    }

    private static Anotacao anotacao(Treino treino) {
        Anotacao anotacao = new Anotacao();
        ReflectionTestUtils.setField(anotacao, "id", UUID.randomUUID());
        anotacao.setEncontro(treino);
        return anotacao;
    }

    private static ImagemEncontro imagem(Treino treino) {
        ImagemEncontro imagem = new ImagemEncontro();
        ReflectionTestUtils.setField(imagem, "id", UUID.randomUUID());
        imagem.setEncontro(treino);
        return imagem;
    }

    @Test
    void aPersonaEOParceiroDeTreinoComLimiteDeSaudeEDestacaOTreinoDaPagina() {
        String semDestaque = parceiro.instrucoes(turma, null);
        assertThat(semDestaque).contains("parceiro de treino", "\"Jiu-jitsu · Turma da noite\"", "sem inventar",
                "com o professor", "profissional de saúde");
        assertThat(semDestaque).doesNotContain("página do treino");

        Treino destaque = treino("2026-11-25", "Raspagem");
        destaque.setTipo(TipoTreino.SPARRING);
        assertThat(parceiro.instrucoes(turma, destaque)).contains("página do treino de 25/11/2026", "Sparring · Raspagem");
    }

    @Test
    void semSemanasNaTurmaOContextoFicaComoONucleoMontou() {
        Treino antigo = treino("2026-08-01", "Armlock");
        ContextoDoAssistente contexto = new ContextoDoAssistente(List.of(anotacao(antigo)), List.of(imagem(antigo)), null, null);
        assertThat(parceiro.selecionarContexto(contexto)).isSameAs(contexto);
    }

    @Test
    void comSemanasSoFicaOMaterialDosTreinosDaJanela() {
        turma.setSemanasDoAssistente(2);                       // de 16/11 em diante
        Treino antigo = treino("2026-11-15", "Armlock");
        Treino noLimite = treino("2026-11-16", "Raspagem");
        Treino recente = treino("2026-11-28", "Passagem");
        List<Anotacao> anotacoes = List.of(anotacao(antigo), anotacao(noLimite), anotacao(recente));
        List<ImagemEncontro> imagens = List.of(imagem(antigo), imagem(recente));

        ContextoDoAssistente resultado = parceiro.selecionarContexto(new ContextoDoAssistente(anotacoes, imagens, recente, null));

        assertThat(resultado.anotacoes()).containsExactly(anotacoes.get(1), anotacoes.get(2));
        assertThat(resultado.imagens()).containsExactly(imagens.get(1));
        assertThat(resultado.destaque()).isSameAs(recente);
    }

    @Test
    void seNadaCaiNaJanelaUsaTodoOMaterial() {
        turma.setSemanasDoAssistente(1);
        Treino antigo = treino("2026-10-01", "Armlock");
        ContextoDoAssistente contexto = new ContextoDoAssistente(List.of(anotacao(antigo)), List.of(), null, null);
        assertThat(parceiro.selecionarContexto(contexto)).isSameAs(contexto);
    }

    @Test
    void semMaterialNaoHaOQueFiltrar() {
        ContextoDoAssistente vazio = new ContextoDoAssistente(List.of(), List.of(), null, null);
        assertThat(parceiro.selecionarContexto(vazio)).isSameAs(vazio);
    }
}
