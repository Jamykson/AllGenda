package com.allgenda.aplicacao.rpgenda;

import java.time.Clock;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import com.allgenda.aplicacao.rpgenda.model.Campanha;
import com.allgenda.aplicacao.rpgenda.model.Modalidade;
import com.allgenda.aplicacao.rpgenda.model.Sessao;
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
import com.allgenda.framework.acesso.AcessoAoGrupo;

// Os dois ganchos do cronista: a persona (instrucoes) e o filtro por arco (selecionarContexto).
class AssistenteCronistaTest {

    private AssistenteCronista cronista;
    private Campanha campanha;

    @BeforeEach
    void setUp() {
        cronista = new AssistenteCronista(mock(EncontroRepository.class), mock(GrupoRepository.class),
                mock(AnotacaoRepository.class), mock(ImagemEncontroRepository.class), mock(AcessoAoGrupo.class),
                mock(ArmazenamentoService.class), mock(ReducaoDeImagem.class), mock(ModeloDeLinguagem.class),
                mock(LimitePerguntasAssistente.class), mock(UsuarioAutenticado.class), Clock.systemDefaultZone(), 10, 1000);
        campanha = new Campanha();
        campanha.setNome("Strahd");
    }

    private Sessao sessao(String data, String titulo, String arco) {
        Sessao sessao = new Sessao();
        ReflectionTestUtils.setField(sessao, "id", UUID.randomUUID());
        sessao.setGrupo(campanha);
        sessao.setData(LocalDate.parse(data));
        sessao.setTitulo(titulo);
        sessao.setModalidade(Modalidade.ONLINE);
        sessao.setArco(arco);
        return sessao;
    }

    private static Anotacao anotacao(Sessao sessao) {
        Anotacao anotacao = new Anotacao();
        ReflectionTestUtils.setField(anotacao, "id", UUID.randomUUID());
        anotacao.setEncontro(sessao);
        return anotacao;
    }

    private static ImagemEncontro imagem(Sessao sessao) {
        ImagemEncontro imagem = new ImagemEncontro();
        ReflectionTestUtils.setField(imagem, "id", UUID.randomUUID());
        imagem.setEncontro(sessao);
        return imagem;
    }

    @Test
    void aPersonaEOCronistaOtimistaDaCampanhaEDestacaAsessaoDaPagina() {
        String semDestaque = cronista.instrucoes(campanha, null);
        assertThat(semDestaque).contains("Cronista", "\"Strahd\"", "otimista", "crônica", "nunca invente");
        assertThat(semDestaque).doesNotContain("A pessoa está na sessão");

        String comDestaque = cronista.instrucoes(campanha, sessao("2026-11-05", "O Castelo", "Barovia"));
        assertThat(comDestaque).contains("A pessoa está na sessão de 05/11/2026", "O Castelo · Barovia");
    }

    @Test
    void comSessaoEmDestaqueSoFicaOMaterialDoArcoDela() {
        Sessao a1 = sessao("2026-10-20", "Chegada", "Barovia");
        Sessao a2 = sessao("2026-10-27", "Vallaki", "Vallaki");
        Sessao a3 = sessao("2026-11-03", "Festival", "Vallaki");
        List<Anotacao> anotacoes = List.of(anotacao(a1), anotacao(a2), anotacao(a3));
        List<ImagemEncontro> imagens = List.of(imagem(a1), imagem(a3));

        ContextoDoAssistente resultado = cronista.selecionarContexto(new ContextoDoAssistente(anotacoes, imagens, a2, null));

        assertThat(resultado.anotacoes()).containsExactly(anotacoes.get(1), anotacoes.get(2));
        assertThat(resultado.imagens()).containsExactly(imagens.get(1));
        assertThat(resultado.destaque()).isSameAs(a2);
    }

    @Test
    void semDestaqueUsaOArcoDaSessaoMaisRecenteComAnotacoes() {
        Sessao a1 = sessao("2026-10-20", "Chegada", "Barovia");
        Sessao a2 = sessao("2026-11-03", "Festival", "Vallaki");
        List<Anotacao> anotacoes = List.of(anotacao(a1), anotacao(a2));

        ContextoDoAssistente resultado = cronista.selecionarContexto(new ContextoDoAssistente(anotacoes, List.of(), null, null));

        assertThat(resultado.anotacoes()).containsExactly(anotacoes.get(1));
    }

    @Test
    void semArcoIdentificavelOContextoFicaComoOnucleoMontou() {
        ContextoDoAssistente vazio = new ContextoDoAssistente(List.of(), List.of(), null, null);
        assertThat(cronista.selecionarContexto(vazio)).isSameAs(vazio);
    }
}
