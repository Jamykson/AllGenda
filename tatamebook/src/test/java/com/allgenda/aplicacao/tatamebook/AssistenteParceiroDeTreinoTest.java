package com.allgenda.aplicacao.tatamebook;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import com.allgenda.aplicacao.tatamebook.model.Modalidade;
import com.allgenda.aplicacao.tatamebook.model.TipoTreino;
import com.allgenda.aplicacao.tatamebook.model.Treino;
import com.allgenda.aplicacao.tatamebook.model.Turma;
import com.allgenda.framework.acesso.AcessoAoGrupo;
import com.allgenda.framework.assistente.JanelaDoMaterial;
import com.allgenda.framework.assistente.LimitePerguntasAssistente;
import com.allgenda.framework.assistente.ModeloDeLinguagem;
import com.allgenda.framework.repository.AnotacaoRepository;
import com.allgenda.framework.repository.EncontroRepository;
import com.allgenda.framework.repository.GrupoRepository;
import com.allgenda.framework.repository.ImagemEncontroRepository;
import com.allgenda.framework.service.ArmazenamentoService;
import com.allgenda.framework.service.ReducaoDeImagem;
import com.allgenda.framework.service.UsuarioAutenticado;

// Os dois ganchos do parceiro de treino: a persona (instrucoes) e o período padrão do material (janelaPadrao).
// O recorte pela janela é do núcleo; ele é testado de ponta a ponta no AssistenteIntegrationTest.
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
    void semSemanasNaTurmaOPadraoETodoOMaterial() {
        assertThat(parceiro.janelaPadrao(turma)).isEqualTo(JanelaDoMaterial.tudo());
    }

    @Test
    void comSemanasNaTurmaOPadraoSaoAsUltimasSemanasDela() {
        turma.setSemanasPadraoDoAssistente(6);
        assertThat(parceiro.janelaPadrao(turma)).isEqualTo(JanelaDoMaterial.ultimasSemanas(6));
    }
}
